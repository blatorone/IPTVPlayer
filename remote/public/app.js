"use strict";
// StreamWatch remote settings page. The session secret comes from the QR code's URL fragment
// (never sent to a server). Everything sent to the device is end-to-end encrypted with
// AES-256-GCM; the relay only forwards ciphertext. Format: see RemoteSessionCrypto.kt.

const enc = new TextEncoder();
const dec = new TextDecoder();
const $ = (id) => document.getElementById(id);
// Empty entries (null/false, e.g. optional notices) are left out instead of showing as "null".
const nativeReplaceChildren = Element.prototype.replaceChildren;
Element.prototype.replaceChildren = function (...nodes) {
  return nativeReplaceChildren.apply(this, nodes.flat(Infinity).filter((node) => node != null && node !== false));
};

// ---------- crypto ----------
const b64url = {
  encode(bytes) {
    let s = "";
    for (const b of bytes) s += String.fromCharCode(b);
    return btoa(s).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
  },
  decode(text) {
    if (!/^[A-Za-z0-9_-]*$/.test(text)) throw new Error("base64url");
    const s = atob(text.replace(/-/g, "+").replace(/_/g, "/") + "===".slice((text.length + 3) % 4));
    return Uint8Array.from(s, (c) => c.charCodeAt(0));
  },
};

async function hkdf(secret, info, length) {
  const base = await crypto.subtle.importKey("raw", secret, "HKDF", false, ["deriveBits"]);
  const bits = await crypto.subtle.deriveBits(
    { name: "HKDF", hash: "SHA-256", salt: new Uint8Array(32), info: enc.encode(info) }, base, length * 8);
  return new Uint8Array(bits);
}

class Session {
  static async create(secretText) {
    const secret = b64url.decode(secretText);
    if (secret.length !== 32) throw new Error("secret");
    const s = new Session();
    s.roomId = b64url.encode(await hkdf(secret, "streamwatch-remote/1 room", 16));
    s.key = await crypto.subtle.importKey("raw", await hkdf(secret, "streamwatch-remote/1 key", 32),
      "AES-GCM", false, ["encrypt", "decrypt"]);
    s.seq = 0;
    s.lastSeen = 0;
    return s;
  }
  aad(role, seq) { return enc.encode(`streamwatch-remote/1|${role}|${seq}`); }
  async seal(text) {
    const seq = ++this.seq;
    const iv = crypto.getRandomValues(new Uint8Array(12));
    const ct = new Uint8Array(await crypto.subtle.encrypt(
      { name: "AES-GCM", iv, additionalData: this.aad("phone", seq), tagLength: 128 }, this.key, enc.encode(text)));
    return `1.${seq}.${b64url.encode(iv)}.${b64url.encode(ct)}`;
  }
  async open(frame) {
    const parts = frame.split(".");
    if (parts.length !== 4 || parts[0] !== "1") return null;
    const seq = Number(parts[1]);
    if (!Number.isSafeInteger(seq) || seq <= this.lastSeen) return null;
    try {
      const plain = await crypto.subtle.decrypt(
        { name: "AES-GCM", iv: b64url.decode(parts[2]), additionalData: this.aad("tv", seq), tagLength: 128 },
        this.key, b64url.decode(parts[3]));
      this.lastSeen = seq;
      return dec.decode(plain);
    } catch { return null; }
  }
}

// ---------- connection ----------
let session = null;
let socket = null;
let state = null;
let deviceThere = false;
let retry = 0;
let ended = false;
let incoming = Promise.resolve();

function setStatus(text, kind = "") {
  const el = $("status");
  el.textContent = text;
  el.className = "status " + kind;
}

function connect() {
  const url = `${location.protocol === "https:" ? "wss" : "ws"}://${location.host}/v1/room/${session.roomId}?role=phone`;
  socket = new WebSocket(url);
  socket.onopen = () => { retry = 0; setStatus(t("status.connectedWaiting"), "warn"); };
  socket.onmessage = (event) => {
    if (typeof event.data !== "string") return;
    incoming = incoming.then(() => receive(event.data));
  };
  socket.onclose = (event) => {
    socket = null;
    deviceThere = false;
    if (event.code === 4003) {
      setStatus(t("status.accessEnded"), "warn");
      $("finish").hidden = true;
      notice(t("notice.accessEnded"));
    } else setStatus(t("status.reconnecting"), "warn");
    if (ended) return;
    retry++;
    if (retry > 40) { setStatus(t("status.noConnection"), "warn"); return; }
    setTimeout(connect, Math.min(1000 * 2 ** Math.min(retry - 1, 4), 15000));
  };
}

async function receive(data) {
  if (data.startsWith("{")) {
    const message = JSON.parse(data);
    if (message.relay === "peer") {
      deviceThere = !!message.present;
      if (!deviceThere) setStatus(t("status.deviceAbsent"), "warn");
    }
    return;
  }
  const text = await session.open(data);
  if (!text) return;
  const message = JSON.parse(text);
  // The device tells its app language; texts of this page follow it.
  if (message.t === "state" && message.language) setLanguage(message.language);
  if (message.t === "state" && (message.mode === "pin" || message.mode === "pinNew")) {
    state = message;
    deviceThere = true;
    renderPinOnly();
  } else if (message.t === "state" && message.mode === "unlock") {
    // A PIN or password protects the settings: nothing is shown before it was entered.
    state = message;
    deviceThere = true;
    renderUnlock();
  } else if (message.t === "result" && state && state.mode === "unlock") {
    if (!message.ok) toast(message.message || t("result.wrong"), true);
  } else if (message.t === "state") {
    state = message;
    applyAccent(message.accent);
    deviceThere = true;
    setStatus(t("status.connectedTo", message.device), "ok");
    $("finish").hidden = false;
    show();
    render();
  } else if (message.t === "result" && state && (state.mode === "pin" || state.mode === "pinNew")) {
    pinResult(message);
  } else if (message.t === "result") {
    if (message.data && message.data.sections) { portalCategories = message.data; renderPortals(); }
    if (message.data && message.data.channelsOf) { channelList = message.data; renderCategories(); }
    if (message.data && message.data.file) downloadBackup(message.data.name, message.data.file);
    if (message.data && message.data.needsPassword && backupImport) { backupImport = { ...backupImport, needsPassword: true, password: null }; renderBackup(); }
    if (message.data && message.data.backupParts) { backupImport = { ...backupImport, info: message.data, parts: message.data.backupParts.slice() }; renderBackup(); }
    if (message.message || !message.ok) toast(message.message || t("result.failed"), !message.ok);
  }
}

async function send(command) {
  if (!socket || socket.readyState !== WebSocket.OPEN || !state) {
    toast(t("toast.noDevice"), true);
    return;
  }
  socket.send(await session.seal(JSON.stringify({ ...command, epoch: state.epoch })));
}

// ---------- helpers ----------
// The page uses the accent colour set in the app.
function applyAccent(hex) {
  if (!/^#[0-9A-Fa-f]{6}$/.test(hex || "")) return;
  const root = document.documentElement.style;
  root.setProperty("--accent", hex);
  root.setProperty("--accent-fill", hex);
  const n = parseInt(hex.slice(1), 16);
  const lum = (0.2126 * ((n >> 16) & 255) + 0.7152 * ((n >> 8) & 255) + 0.0722 * (n & 255)) / 255;
  root.setProperty("--on-accent", lum > 0.6 ? "#111" : "#fff");
}

function el(tag, props = {}, ...children) {
  const node = document.createElement(tag);
  for (const [key, value] of Object.entries(props)) {
    if (key.startsWith("on")) node.addEventListener(key.slice(2), value);
    else if (key === "class") node.className = value;
    else if (value === true) node.setAttribute(key, "");
    else if (value !== false && value != null) node.setAttribute(key, value);
  }
  for (const child of children.flat()) if (child != null) node.append(child);
  return node;
}
const switchButton = (on, label, onClick) =>
  el("button", { class: "switch", role: "switch", "aria-checked": String(!!on), "aria-label": label, onclick: onClick });
// Visibility: an open eye = shown, a crossed-out eye = hidden (like on the TV).
const EYE_OPEN = '<path d="M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5c-1.73-4.39-6-7.5-11-7.5zM12 17a5 5 0 1 1 0-10 5 5 0 0 1 0 10zm0-8a3 3 0 1 0 0 6 3 3 0 0 0 0-6z"/>';
// Launch choice: open here (arrow out of a box) and copy the link (two sheets).
const ICON_OPEN = '<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14 4h6v6"/><path d="M20 4l-9 9"/><path d="M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5"/></svg>';
const ICON_COPY = '<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="11" height="11" rx="2"/><path d="M5 15V5a1 1 0 0 1 1-1h10"/></svg>';
const EYE_OFF = '<path d="M12 7a5 5 0 0 1 5 5c0 .65-.13 1.26-.36 1.83l2.92 2.92A11.8 11.8 0 0 0 23 12c-1.73-4.39-6-7.5-11-7.5-1.4 0-2.74.25-3.98.7l2.16 2.16C10.74 7.13 11.35 7 12 7zM2 4.27l2.74 2.74A11.8 11.8 0 0 0 1 12c1.73 4.39 6 7.5 11 7.5 1.55 0 3.03-.3 4.38-.84l.42.42L19.73 22 21 20.73 3.27 3 2 4.27zm5.53 5.53 1.55 1.55A3 3 0 0 0 12.65 14.92l1.55 1.55A5 5 0 0 1 7.53 9.8zm4.31-.78 3.15 3.15.02-.16a3 3 0 0 0-3-3l-.17.01z"/>';
function eyeButton(shown, label, onClick) {
  const button = el("button", { class: "eye" + (shown ? " on" : ""), "aria-pressed": String(!!shown), "aria-label": label, title: label, onclick: onClick });
  button.innerHTML = '<svg viewBox="0 0 24 24" width="24" height="24" fill="currentColor" aria-hidden="true">' + (shown ? EYE_OPEN : EYE_OFF) + "</svg>";
  return button;
}
let toastTimer;
function toast(text, error = false) {
  const box = $("toast");
  box.textContent = text;
  box.className = "show" + (error ? " error" : "");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { box.className = ""; }, 3500);
}
function notice(text) { $("portal-notice").replaceChildren(el("div", { class: "notice" }, text)); }
function show() {
  $("intro").hidden = true; $("tabs").hidden = false; $("app").hidden = false;
  if (!$("page-title").textContent) switchTab(tab);
}

// A large digit pad like on the TV: dots for the digits, 1–9, ⌫, 0, OK. Returns the parts to show.
// With [length] and [auto] the PIN is taken as soon as it is complete; otherwise OK confirms
// (at least 4 digits, or exactly [length]).
function digitPad(onSubmit, length = null, auto = true) {
  let pin = "";
  const dots = el("div", { class: "pin-dots", "aria-live": "polite" });
  const draw = () => {
    dots.replaceChildren(...Array.from({ length: length || Math.max(4, pin.length) },
      (_, i) => el("span", { class: "pin-dot" + (i < pin.length ? " on" : "") })));
    dots.setAttribute("aria-label", String(pin.length));
  };
  const submit = () => {
    if (pin.length < 4) { toast(t("pin.min4"), true); return; }
    if (length && pin.length !== length) { toast(t("pin.digits", length), true); return; }
    const value = pin;
    pin = "";
    draw();
    onSubmit(value);
  };
  const key = (label) => el("button", { type: "button", class: "pin-key" + (label === "OK" ? " primary" : label === "⌫" ? " pin-back" : ""),
    "aria-label": label === "⌫" ? "⌫" : null, onclick: () => {
      if (navigator.vibrate) navigator.vibrate(10);
      if (label === "⌫") pin = pin.slice(0, -1);
      else if (label === "OK") return submit();
      else if (pin.length < (length || 12)) pin += label;
      draw();
      if (auto && length && pin.length === length) submit();
    } }, label === "OK" ? t("common.ok") : label);
  draw();
  return [dots, el("div", { class: "pin-pad" }, ["1","2","3","4","5","6","7","8","9","⌫","0","OK"].map(key))];
}

// PIN or password asked inside the page: a page of its own over everything (the tab bar is
// covered); Abbrechen or a correct entry returns to where it was asked.
// [password]: the asked PIN is a password (text); by default as the device reports it.
function askPin(title, password = !!(state && state.parental && state.parental.pinPassword)) {
  return new Promise((resolve) => {
    const page = $("pin-page");
    const done = (value) => {
      page.hidden = true;
      page.replaceChildren();
      document.body.classList.remove("pin-open");
      resolve(value);
    };
    const cancel = el("button", { type: "button", class: "pin-cancel", onclick: () => done(null) }, t("common.cancel"));
    const entry = password ? [passwordForm(t("pw.label"), done)] : digitPad(done);
    page.replaceChildren(el("div", { class: "pin-sheet" }, el("h1", {}, title), ...entry, cancel));
    document.body.classList.add("pin-open");
    page.hidden = false;
  });
}
// A new PIN or password inside the page: the same steps as from the TV, on a page of their own.
function askNewPin(context) {
  return new Promise((resolve) => {
    const page = $("pin-page");
    const done = (value) => {
      page.hidden = true;
      page.replaceChildren();
      document.body.classList.remove("pin-open");
      resolve(value);
    };
    const show = (...children) => page.replaceChildren(el("div", { class: "pin-sheet" }, ...children));
    document.body.classList.add("pin-open");
    page.hidden = false;
    newSecretFlow(show, context, done, () => done(null));
  });
}

// ---------- rendering ----------
let tab = "portals";
let categorySection = "LIVE";

function render() {
  if (!state) return;
  // Keep the title in the current language (it may change with the app language).
  const active = [...$("tabs").children].find((b) => b.dataset.tab === tab);
  if (active) $("page-title").textContent = active.textContent.trim();
  renderPortals();
  renderCountries();
  renderCategories();
  renderParental();
  renderSettings();
  renderBackup();
}

function renderPortals() {
  const notes = [];
  if (state.busy) notes.push(el("div", { class: "notice" }, state.busy));
  if (state.error) notes.push(el("div", { class: "notice error" }, state.error));
  $("portal-notice").replaceChildren(...notes);
  const merge = state.settings.find((s) => s.id === "merge");
  $("portal-merge").replaceChildren(...(merge && state.portals.length > 1
    ? [settingRow(merge, (value) => send({ t: "set", id: merge.id, value })),
       el("p", { class: "hint" }, merge.value
         ? t("portal.mergeOn")
         : t("portal.mergeOff"))]
    : []));
  if (!state.portals.length) {
    $("portal-list").replaceChildren(el("p", { class: "hint" }, t("portal.none")));
    return;
  }
  $("portal-list").replaceChildren(...state.portals.map((p) => el("div", { class: "card" },
    el("div", { class: "row", style: "border:none;padding:0;margin:0;background:none" },
      el("span", { class: "label" }, el("b", {}, p.label), p.active ? " · " + t("portal.active") : "",
        el("span", { class: "sub" }, p.address),
        el("span", { class: "sub" }, t("portal.macValue", p.mac)),
        el("span", { class: "sub" }, p.expiry ? t("portal.expiry", p.expiry) : t("portal.expiryUnknown"))),
      switchButton(p.enabled, p.enabled ? t("portal.disable") : t("portal.enable"),
        () => send({ t: "portalEnabled", id: p.id, enabled: !p.enabled }))),
    el("div", { class: "row-actions" },
      el("span", { class: "badge " + (p.reachable === true ? "ok" : p.reachable === false ? "bad" : "") },
        p.reachable === true ? t("portal.reachable") : p.reachable === false ? t("portal.unreachable") : t("portal.unknown")),
      el("button", { class: p.preferred ? "preferred" : "", "aria-pressed": String(!!p.preferred),
        title: t("portal.preferredTip"),
        onclick: () => send({ t: "portalPreferred", id: p.id, preferred: !p.preferred }) },
        p.preferred ? t("portal.preferred") : t("portal.prefer")),
      el("button", { onclick: () => {
        if (portalCategories && portalCategories.id === p.id) { portalCategories = null; renderPortals(); }
        else send({ t: "portalCategories", id: p.id });
      } }, portalCategories && portalCategories.id === p.id ? t("portal.closeCategories") : t("portal.categories")),
      el("button", { onclick: () => { editingPortal = editingPortal === p.id ? null : p.id; renderPortals(); } },
        editingPortal === p.id ? t("portal.close") : t("portal.edit")),
      el("button", { class: "danger", onclick: () => {
        if (confirm(t("portal.removeConfirm", p.label))) send({ t: "portalRemove", id: p.id });
      } }, t("portal.remove"))),
    editingPortal === p.id ? portalEditForm(p) : null,
    portalCategories && portalCategories.id === p.id ? categoryOverview(portalCategories) : null)));
}

// The provider's own categories of one portal (read-only), to see which countries it offers.
let portalCategories = null;
let overviewSection = "LIVE";
function categoryOverview(data) {
  const names = { LIVE: t("cat.live"), MOVIES: t("cat.movies"), SERIES: t("cat.series") };
  const list = data.sections[overviewSection] || [];
  const countries = new Map();
  for (const c of list) countries.set(c.country, (countries.get(c.country) || 0) + 1);
  const summary = [...countries].sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0])).map(([c, n]) => `${c} ${n}`).join(" · ");
  return el("div", { class: "edit-form" },
    el("div", { class: "segments" }, Object.keys(names).map((key) => el("button", {
      class: key === overviewSection ? "active" : "",
      onclick: () => { overviewSection = key; renderPortals(); } }, `${names[key]} (${(data.sections[key] || []).length})`))),
    list.length
      ? [el("p", { class: "hint" }, summary),
         el("div", { class: "category-overview" }, list.map((c) => el("div", { class: "overview-row" },
           el("span", {}, c.name), el("span", { class: "sub" }, [c.country, c.count].filter((v) => v != null).join(" · ")))))]
      : el("p", { class: "hint" }, t("overview.none")));
}

let editingPortal = null;
function portalEditForm(p) {
  const address = el("input", { type: "url", inputmode: "url", value: p.address });
  const mac = el("input", { value: p.mac, autocapitalize: "characters" });
  return el("form", { class: "edit-form", autocomplete: "off", onsubmit: (e) => {
    e.preventDefault();
    const a = address.value.trim();
    if (!/^https?:\/\//i.test(a)) { toast(t("portal.addrInvalid"), true); return; }
    editingPortal = null;
    send({ t: "portalEdit", id: p.id, address: a, mac: mac.value.trim() });
  } },
  el("label", {}, t("portal.address"), address),
  el("label", {}, t("portal.mac"), mac),
  el("button", { type: "submit", class: "primary" }, t("portal.saveReload")));
}

// Countries are chosen here first and sent to the device only with "Übernehmen".
let countryDraft = null;
let askedBefore = false;
const savedCountries = () => state.countries.filter((c) => c.selected).map((c) => c.code);

function switchTab(name) {
  tab = name;
  for (const b of $("tabs").children) b.classList.toggle("active", b.dataset.tab === name);
  for (const n of ["portals", "countries", "categories", "parental", "settings", "backup"]) $(`tab-${n}`).hidden = n !== name;
  // The page title follows the tab (like the title bar of an app); settings return to their list.
  const label = [...$("tabs").children].find((b) => b.dataset.tab === name);
  $("page-title").textContent = label ? label.textContent.trim() : "";
  if (name === "settings") { settingsSection = null; if (state) renderSettings(); }
  window.scrollTo(0, 0);
}

function renderCountries() {
  // After a portal was loaded the device asks for the countries: answer it here.
  if (state.askCountries && !askedBefore) {
    countryDraft = savedCountries();
    switchTab("countries");
  }
  askedBefore = state.askCountries;
  $("country-ask").replaceChildren(...(state.askCountries ? [el("div", { class: "notice ask" },
    t("country.ask"),
    el("div", { class: "row-actions" }, el("button", { onclick: () => {
      countryDraft = null;
      send({ t: "countriesLater" });
    } }, t("country.later"))))] : []));
  const selected = countryDraft ?? savedCountries();
  const changed = countryDraft !== null && countryDraft.join() !== savedCountries().join();
  $("country-apply").disabled = !changed && !state.askCountries;
  $("country-reset").disabled = !changed;
  const query = $("country-search").value.trim().toLowerCase();
  const items = state.countries.filter((c) => !query || c.name.toLowerCase().includes(query) || c.code.toLowerCase() === query);
  $("country-list").replaceChildren(...items.map((c) => {
    const on = selected.includes(c.code);
    return el("div", { class: "row" },
      el("span", { class: "label" }, c.name, on ? el("span", { class: "sub" }, t("country.position", selected.indexOf(c.code) + 1)) : null),
      switchButton(on, c.name, () => {
        countryDraft = on ? selected.filter((x) => x !== c.code) : [...selected, c.code];
        renderCountries();
      }));
  }));
  if (!items.length) $("country-list").replaceChildren(el("p", { class: "hint" }, t("country.none")));
}

function visibleCategories() {
  const query = $("category-search").value.trim().toLowerCase();
  return (state.categories[categorySection] || []).filter((c) => !query || c.name.toLowerCase().includes(query));
}

// The channels of one Live-TV category (opened with "Sender"): visibility and XMLTV name.
let channelList = null;
function channelPanel(list) {
  const names = list.channels.map((c) => c.name);
  const allShown = list.channels.every((c) => !c.hidden);
  const hide = (ids, hidden) => send({ t: "channelsHidden", category: list.channelsOf, ids, hidden });
  return el("div", { class: "channels" },
    el("div", { class: "row" }, el("span", { class: "label" }, t("ch.all")),
      eyeButton(allShown, t("ch.all"), () => hide(names, allShown))),
    ...list.channels.map((c) => el("div", { class: "row" },
      el("span", { class: "label" }, c.name,
        el("span", { class: "sub" }, t("ch.epgSub", c.epg) + (c.epgChanged ? " · " + t("ch.epgChanged") : ""))),
      el("button", { onclick: () => {
        const value = prompt(t("ch.epgPrompt"), c.epg);
        if (value !== null) send({ t: "epgName", category: list.channelsOf, name: c.name, value });
      } }, t("ch.epg")),
      eyeButton(!c.hidden, t("cat.showAria", c.name), () => hide([c.name], !c.hidden)))));
}

function renderCategories() {
  for (const b of $("category-sections").children) b.classList.toggle("active", b.dataset.section === categorySection);
  const items = visibleCategories();
  const canLock = state.parental.hasPin;
  // Live-TV categories get a "Sender" button; its channel list opens below the row.
  const live = categorySection === "LIVE";
  $("category-list").replaceChildren(...items.flatMap((c) => {
    const open = live && channelList && channelList.channelsOf === c.id;
    const row = el("div", { class: "row" },
      el("span", { class: "label" }, c.name),
      live ? el("button", { onclick: () => {
        if (open) { channelList = null; renderCategories(); }
        else send({ t: "channels", category: c.id });
      } }, open ? t("ch.close") : t("ch.channels")) : null,
      canLock ? el("button", { class: "lock", "aria-pressed": String(c.locked), title: t("cat.lockTip"),
        onclick: async () => {
          const pin = c.locked ? await askPin(t("pin.unlockTitle")) : undefined;
          if (c.locked && !pin) return;
          send({ t: "categoryLock", section: categorySection, id: c.id, locked: !c.locked, pin });
        } }, c.locked ? "🔒" : "🔓") : null,
      eyeButton(!c.hidden, t("cat.showAria", c.name),
        () => send({ t: "categories", section: categorySection, ids: [c.id], hidden: !c.hidden })));
    return open ? [row, channelPanel(channelList)] : [row];
  }));
  if (!items.length) $("category-list").replaceChildren(el("p", { class: "hint" }, t("cat.none")));
}

// A setting with "showIf" is shown only while the other setting has that value.
function visibleSetting(s) {
  if (!s.showIf) return true;
  const other = state.settings.find((o) => o.id === s.showIf.id);
  return !!other && String(other.value) === s.showIf.value;
}

function settingRow(s, onChange) {
  if (s.type === "info") {
    return el("div", { class: "row" }, el("span", { class: "label" }, s.label,
      el("span", { class: "sub" }, s.text),
      s.link ? el("a", { class: "sub", href: s.link, target: "_blank", rel: "noopener noreferrer" }, s.link) : null));
  }
  if (s.type === "action") {
    return el("div", { class: "row" }, el("span", { class: "label" }, ...s.label.split("\n").map((line, i) =>
      i === 0 ? line : el("span", { class: "sub" }, line))),
      el("button", { onclick: () => send({ t: "action", id: s.id }) }, s.button));
  }
  if (s.type === "input") {
    const input = el("input", { type: s.secret ? "password" : "url", placeholder: s.hint, autocomplete: "off",
      autocapitalize: "off", spellcheck: "false" });
    return el("form", { class: "row input-row", autocomplete: "off", onsubmit: (e) => {
      e.preventDefault();
      const value = input.value.trim();
      if (!value) return;
      input.value = "";
      input.blur();
      send({ t: "input", id: s.id, value });
    } }, el("label", { class: "label" }, s.label, input), el("button", { type: "submit", class: "primary" }, s.button));
  }
  if (s.type === "choice" && s.options.some((o) => o.color)) {
    const current = s.options.find((o) => o.value === s.value);
    return el("div", { class: "row color-row" },
      el("span", { class: "label" }, s.label, el("span", { class: "sub" }, current ? current.label : "")),
      el("div", { class: "swatches" }, s.options.map((o) => el("button", {
        class: "swatch", style: `background:${o.color}`, title: o.label, "aria-label": o.label,
        "aria-pressed": String(o.value === s.value), onclick: () => onChange(o.value) }))));
  }
  let control;
  if (s.type === "toggle") control = switchButton(s.value, s.label, () => onChange(!s.value));
  else if (s.type === "choice") {
    control = el("select", { "aria-label": s.label, onchange: (e) => onChange(e.target.value) },
      s.options.map((o) => el("option", { value: o.value, selected: o.value === s.value }, o.label)));
  } else {
    control = el("div", { class: "stepper" },
      el("button", { "aria-label": t("stepper.less"), disabled: s.value - s.step < s.min, onclick: () => onChange(s.value - s.step) }, "−"),
      el("span", {}, `${s.value} ${s.unit}`),
      el("button", { "aria-label": t("stepper.more"), disabled: s.value + s.step > s.max, onclick: () => onChange(s.value + s.step) }, "+"));
  }
  return el("div", { class: "row" }, el("span", { class: "label" }, s.label), control);
}

// A question with a few answers on a page of its own (like the PIN steps); null when cancelled.
function askChoice(title, options) {
  return new Promise((resolve) => {
    const page = $("pin-page");
    const done = (value) => {
      page.hidden = true;
      page.replaceChildren();
      document.body.classList.remove("pin-open");
      resolve(value);
    };
    page.replaceChildren(el("div", { class: "pin-sheet" }, el("h1", {}, title),
      el("div", { class: "pin-choices" }, options.map(([label, value]) =>
        el("button", { type: "button", class: "pin-choice", onclick: () => done(value) }, label))),
      el("button", { type: "button", class: "pin-cancel", onclick: () => done(null) }, t("common.cancel"))));
    document.body.classList.add("pin-open");
    page.hidden = false;
  });
}

// "Sperren" like on the device: Kindersicherung and Einstellungsschutz each with their own PIN
// (or one shared), the areas always. Nothing waits for a PIN that is not needed for it.
function renderParental() {
  const p = state.parental;
  const kidsPw = p.parentalPinPassword ?? p.pinPassword;
  const settingsPw = p.settingsPinPassword ?? p.pinPassword;
  // Older apps know no settings-PIN commands: then that PIN is set on the device, as before.
  const modern = p.ownSettingsPin !== undefined;
  const fields = new Map(state.settings.filter((s) => s.id.startsWith("parental."))
    .map((s) => [s.id.slice("parental.".length), s]));
  // Like on the device: lockAdult off and leaving kids mode need the PIN; with a settings PIN,
  // every change of the Einstellungsschutz and of the areas needs that one.
  const settingsField = (f) => ["protectSettings", "lockPortals", "lockCategories"].includes(f) || f.startsWith("area.");
  const needsPin = (field, value) =>
    (field === "lockAdult" && value === false) || (field === "kidsMode" && value === false) ||
    (p.hasSettingsPin && settingsField(field) && !(field === "protectSettings" && value === true));
  const row = (field) => {
    const s = fields.get(field);
    return s ? settingRow(s, async (value) => {
      let pin;
      if (needsPin(field, value)) {
        pin = field === "kidsMode" ? await askPin(t("pin.endKids"), kidsPw)
          : settingsField(field) ? await askPin(t("pin.enterSettings"), settingsPw)
          : await askPin(t("pin.enterKids"), kidsPw);
        if (!pin) return;
      }
      send({ t: "parental", field, value, pin });
    }) : null;
  };
  const rows = (prefix) => [...fields.keys()].filter((f) => f.startsWith(prefix)).map(row);

  // ---- Kindersicherung ----
  const setKidsPin = async () => {
    // With an own settings PIN the Kindersicherung can use the same one (as on the device).
    const same = modern && p.ownSettingsPin ? await askChoice(t("parental.whichPin"),
      [[t("parental.sameAsSettings"), true], [t("parental.ownPin"), false]]) : false;
    if (same === null) return;
    if (same) {
      const current = await askPin(t("pin.enterSettings"), settingsPw);
      if (current) send({ t: "pinFromSettings", current });
    } else {
      const pin = await askNewPin(t("parental.kidsHeading"));
      if (pin) send({ t: "pin", pin });
    }
  };
  const kids = el("div", { class: "card" }, el("h2", {}, t("parental.kidsHeading")),
    el("p", { class: "hint" }, t("parental.kidsHint")),
    !p.hasPin ? el("button", { class: "primary", onclick: setKidsPin }, t("parental.setPin")) : [
      p.kidsMode ? el("div", { class: "notice" }, t("parental.kidsActive")) : null,
      row("lockAdult"), row("kidsMode"), row("kidsAge"),
      el("div", { class: "row-actions" },
        el("button", { onclick: async () => {
          const current = await askPin(t("pin.enterKids"), kidsPw); if (!current) return;
          const pin = await askNewPin(t("parental.kidsHeading")); if (pin) send({ t: "pin", pin, current });
        } }, t("parental.changePin")),
        el("button", { onclick: async () => {
          const current = await askPin(t("pin.enterKids"), kidsPw); if (!current) return;
          if (p.separateKidsPin) send({ t: "kidsPin", pin: null, current });
          else { const pin = await askNewPin(t("pin.endKids")); if (pin) send({ t: "kidsPin", pin, current }); }
        } }, p.separateKidsPin ? t("parental.kidsPinRemove") : t("parental.kidsPinSet")),
        el("button", { class: "danger", onclick: async () => {
          if (!confirm(t("parental.removePinConfirm"))) return;
          const current = await askPin(t("pin.enterKids"), kidsPw); if (current) send({ t: "pinRemove", current });
        } }, t("parental.removePin"))),
      el("h3", {}, t("parental.kidsAccountHeading")),
      el("p", { class: "hint" }, p.kidsAccount ? t("parental.kidsAccountInfo", p.kidsAccount) : t("parental.kidsAccountNone")),
      ...rows("kidsArea."), row("kidsShare"), row("startProfile"),
      el("div", { class: "row-actions" },
        el("button", { onclick: () => {
          const name = (prompt(t("parental.kidsNamePrompt"), p.kidsAccount || "") || "").trim();
          if (name) send({ t: "parental", field: "kidsName", value: name });
        } }, p.kidsAccount ? t("parental.rename") : t("parental.createKids")),
        p.kidsAccount ? el("button", { class: "danger", onclick: async () => {
          if (!confirm(t("parental.removeKidsConfirm", p.kidsAccount))) return;
          const pin = await askPin(t("pin.enterKids"), kidsPw);
          if (pin) send({ t: "parental", field: "kidsRemove", value: true, pin });
        } }, t("parental.removeKids")) : null),
    ]);

  // ---- Einstellungsschutz ----
  // With a Kindersicherung PIN the settings can use the same one, or an own one.
  const chooseSettingsPin = async (current) => {
    const same = p.hasPin ? await askChoice(t("parental.whichPin"),
      [[t("parental.sameAsKids"), true], [t("parental.ownPin"), false]]) : false;
    if (same === null) return;
    const extra = current ? { current } : {};
    if (same) {
      const confirmPin = await askPin(t("pin.enterKids"), kidsPw);
      if (confirmPin) send({ t: "settingsPin", shared: true, confirm: confirmPin, ...extra });
    } else {
      const pin = await askNewPin(t("parental.protectHeading"));
      if (pin) send({ t: "settingsPin", pin, ...extra });
    }
  };
  const protection = el("div", { class: "card" }, el("h2", {}, t("parental.protectHeading")),
    el("p", { class: "hint" }, t("parental.protectHint")),
    !p.hasSettingsPin ? (modern ? el("button", { class: "primary", onclick: () => chooseSettingsPin(null) }, t("parental.setPin"))
      : el("p", { class: "hint" }, t("parental.settingsPinHint"))) : [
      modern ? el("p", { class: "hint" }, p.ownSettingsPin ? t("parental.protectOwn") : t("parental.protectShared")) : null,
      row("protectSettings"), row("lockPortals"), row("lockCategories"),
      !modern ? null : el("div", { class: "row-actions" },
        el("button", { onclick: async () => {
          const current = await askPin(t("pin.enterSettings"), settingsPw);
          if (current) chooseSettingsPin(current);
        } }, t("parental.changePin")),
        el("button", { class: "danger", onclick: async () => {
          if (!confirm(t("parental.removeSettingsPinConfirm"))) return;
          const current = await askPin(t("pin.enterSettings"), settingsPw);
          if (current) send({ t: "settingsPinRemove", current });
        } }, t("parental.removeSettingsPin"))),
    ],
    el("h3", {}, t("parental.areasHeading")),
    ...rows("area."));

  $("parental").replaceChildren(kids, protection, el("p", { class: "hint" }, t("parental.categoriesHint")));
}

function renderSettings() {
  // Do not rebuild the page while something is being typed; it is redrawn when the field is left.
  const typing = document.activeElement;
  if (typing && typing.tagName === "INPUT" && $("settings").contains(typing)) {
    typing.onblur = () => { typing.onblur = null; setTimeout(renderSettings, 0); };
    return;
  }
  const groups = new Map();
  for (const s of state.settings) {
    if (s.id.startsWith("parental.") || !visibleSetting(s)) continue;
    if (!groups.has(s.section)) groups.set(s.section, []);
    groups.get(s.section).push(s);
  }
  // Like the app: first the list of sections, a tap opens the section as its own page.
  const names = [...groups.keys()];
  if (settingsSection && !names.includes(settingsSection)) settingsSection = null;
  if (!settingsSection) {
    $("settings").replaceChildren(el("div", { class: "list-group" }, names.map((name) => el("button", {
      class: "list-item", onclick: () => { settingsSection = name; window.scrollTo(0, 0); renderSettings(); },
    }, el("span", {}, name), el("span", { class: "chevron", "aria-hidden": "true" }, "›")))));
    return;
  }
  $("settings").replaceChildren(
    el("button", { class: "back-link", onclick: () => { settingsSection = null; window.scrollTo(0, 0); renderSettings(); } },
      el("span", { "aria-hidden": "true" }, "‹"), " ", settingsSection),
    el("div", { class: "list-group" },
      (groups.get(settingsSection) || []).map((s) => settingRow(s, (value) => send({ t: "set", id: s.id, value })))));
}
let settingsSection = null;

// ---------- events ----------
$("tabs").addEventListener("click", (e) => {
  const button = e.target.closest("button[data-tab]");
  if (button) switchTab(button.dataset.tab);
});
$("country-apply").addEventListener("click", () => {
  send({ t: "countries", codes: countryDraft ?? savedCountries(), confirm: true });
  countryDraft = null;
});
$("country-reset").addEventListener("click", () => { countryDraft = null; renderCountries(); });
$("category-sections").addEventListener("click", (e) => {
  const button = e.target.closest("button[data-section]");
  if (!button) return;
  categorySection = button.dataset.section;
  renderCategories();
});
$("country-search").addEventListener("input", () => state && renderCountries());
$("category-search").addEventListener("input", () => state && renderCategories());
$("category-show-all").addEventListener("click", () => {
  const ids = visibleCategories().map((c) => c.id);
  if (ids.length) send({ t: "categories", section: categorySection, ids, hidden: false });
});
$("category-hide-all").addEventListener("click", () => {
  const ids = visibleCategories().map((c) => c.id);
  if (ids.length && confirm(t("cat.hideConfirm", ids.length))) send({ t: "categories", section: categorySection, ids, hidden: true });
});
// ---------- add a source (like in the app) ----------
// Stalker: address kind (http/https + server + /c, or an own address), MAC prefix and device digits, and
// optional access data. Xtream: server, user name, password. M3U: playlist link. All: guide and User-Agent.
const sourceForm = $("portal-form");
let sourceKind = "stalker";
function showOnly(selector, attribute, value) {
  for (const node of sourceForm.querySelectorAll(selector)) node.hidden = node.getAttribute(attribute) !== value;
}
function setSourceKind(kind) {
  sourceKind = kind;
  for (const button of document.querySelectorAll("#source-kind button")) button.classList.toggle("active", button.dataset.kind === kind);
  showOnly("[data-kind-only]", "data-kind-only", kind);
}
// One dropdown (0–9, A–F) per digit, a colon after every second one.
function hexDigits(container, name) {
  for (let i = 0; i < 6; i++) {
    if (i > 0 && i % 2 === 0) container.append(el("span", { class: "mac-colon" }, ":"));
    const select = el("select", { name: name + i, class: "hex", "aria-label": name + " " + (i + 1) });
    for (const digit of "0123456789ABCDEF") select.append(el("option", { value: digit }, digit));
    container.append(select);
  }
}
hexDigits($("mac-own"), "own");
hexDigits($("mac-device"), "dev");
const digitsOf = (name) => [0, 1, 2, 3, 4, 5].map((i) => sourceForm[name + i].value).join("");
function stalkerMac() {
  const prefix = sourceForm.prefix.value === "custom" ? digitsOf("own") : sourceForm.prefix.value;
  const hex = (prefix + digitsOf("dev")).toUpperCase().replace(/[^0-9A-F]/g, "");
  return hex.length === 12 ? hex.match(/../g).join(":") : null;
}
function updateStalker() {
  showOnly("[data-mode]", "data-mode", sourceForm.mode.value === "custom" ? "custom" : "host");
  showOnly("[data-prefix]", "data-prefix", sourceForm.prefix.value === "custom" ? "custom" : "none");
  $("mac-line").classList.toggle("own", sourceForm.prefix.value === "custom");
  showOnly("[data-epg]", "data-epg", sourceForm.epgMode.value);
  $("mac-preview").textContent = t("source.macPreview", stalkerMac() || "–");
}
for (const button of document.querySelectorAll("#source-kind button")) button.addEventListener("click", () => setSourceKind(button.dataset.kind));
for (const name of ["mode", "epgMode"]) sourceForm[name].addEventListener("change", updateStalker);
// All MAC dropdowns (prefix, own prefix, device digits) sit in one line.
$("mac-line").addEventListener("change", updateStalker);
// Back from the own prefix to the list.
$("mac-back").addEventListener("click", () => { sourceForm.prefix.value = "00:1A:79"; updateStalker(); });
updateStalker();

// A link with user name and password in it (…/get.php?username=…&password=…): an Xtream account.
function xtreamAccess(text) {
  try {
    const url = new URL(text.trim());
    const user = url.searchParams.get("username"), password = url.searchParams.get("password");
    if (user && password) return { server: url.origin, user, password };
    const parts = url.pathname.split("/").filter(Boolean);
    if (parts.length >= 4 && ["live", "movie", "series"].includes(parts[0])) return { server: url.origin, user: parts[1], password: parts[2] };
  } catch {}
  return null;
}
for (const name of ["server", "playlist"]) sourceForm[name].addEventListener("input", (e) => {
  const access = xtreamAccess(e.target.value);
  if (!access) return;
  setSourceKind("xtream");
  sourceForm.server.value = access.server;
  sourceForm.user.value = access.user;
  sourceForm.password.value = access.password;
  toast(t("source.xtreamFound"));
});

sourceForm.addEventListener("submit", (e) => {
  e.preventDefault();
  const form = sourceForm;
  const extra = {
    userAgent: form.userAgent.value.trim(),
    epgUrl: form.epgMode.value === "external" ? form.epgUrl.value.trim() : "",
  };
  const isLink = (value) => /^https?:\/\//i.test(value);
  if (sourceKind === "xtream") {
    const address = form.server.value.trim(), user = form.user.value.trim(), password = form.password.value;
    if (!isLink(address)) { toast(t("portal.addrInvalid"), true); return; }
    if (!user || !password) { toast(t("source.xtreamMissing"), true); return; }
    send({ t: "portalAdd", kind: "xtream", address, user, password, ...extra });
  } else if (sourceKind === "m3u") {
    const address = form.playlist.value.trim();
    if (!isLink(address)) { toast(t("portal.addrInvalid"), true); return; }
    send({ t: "portalAdd", kind: "m3u", address, ...extra });
  } else {
    let address = form.custom.value.trim();
    if (form.mode.value !== "custom") {
      const host = form.host.value.trim().replace(/^https?:\/\//i, "").replace(/^\/+|\/+$/g, "").replace(/\/c$/i, "");
      address = host ? form.mode.value + host + "/c" : "";
    }
    if (!isLink(address)) { toast(t("portal.addrInvalid"), true); return; }
    const mac = stalkerMac();
    if (!mac) { toast(t("portal.macMissing"), true); return; }
    send({ t: "portalAdd", address, mac, login: form.login.value.trim(), password: form.loginPassword.value,
      serial: form.serial.value.trim(), deviceId: form.deviceId.value.trim(), deviceId2: form.deviceId2.value.trim(), ...extra });
  }
  form.reset();
  setSourceKind("stalker");
  updateStalker();
});

// ---------- start ----------
(async () => {
  setStatus(t("status.connecting"));
  if (!window.isSecureContext || !crypto.subtle) {
    setStatus(t("status.unsupported"), "warn");
    return;
  }
  const fromHash = new URLSearchParams(location.hash.slice(1)).get("s");
  // Opened from the QR code: first the choice "Seite öffnen" or "Link kopieren" (e.g. to paste the link
  // into another browser). Nothing is connected before, so the copied link still works.
  if (fromHash && !sessionStorage.getItem("sw-chosen")) {
    const link = location.href;
    history.replaceState(null, "", location.pathname);
    const open = await new Promise((resolve) => {
      // A centred card in the app's look: logo, title in the app gradient, two buttons of equal width.
      const note = el("p", { class: "launch-note", "aria-live": "polite" });
      const logo = document.querySelector(".brand .mark").cloneNode(true);
      logo.setAttribute("class", "launch-logo");
      const withIcon = (icon, text) => {
        const button = el("button", { class: "launch-btn" });
        const glyph = el("span", { class: "launch-icon", "aria-hidden": "true" });
        glyph.innerHTML = icon;
        button.append(glyph, el("span", {}, text));
        return button;
      };
      const openButton = withIcon(ICON_OPEN, t("launch.open"));
      openButton.classList.add("launch-primary");
      openButton.onclick = () => resolve(true);
      const copyButton = withIcon(ICON_COPY, t("launch.copy"));
      copyButton.classList.add("launch-secondary");
      copyButton.onclick = async () => {
        try {
          await navigator.clipboard.writeText(link);
          note.textContent = t("launch.copied");
          copyButton.classList.add("done");
        } catch { note.textContent = link; }
      };
      $("intro").replaceChildren(
        el("div", { class: "launch" },
          logo,
          el("h1", { class: "launch-title" }, t("launch.title")),
          el("p", { class: "launch-text" }, t("launch.text")),
          el("div", { class: "launch-actions" }, openButton, copyButton),
          note));
      setStatus(t("launch.status"));
    });
    if (!open) return;
    const intro = el("p");
    intro.innerHTML = t("intro.text");
    $("intro").replaceChildren(el("h1", {}, t("intro.title")), intro);
    sessionStorage.setItem("sw-chosen", "1");
    setStatus(t("status.connecting"));
  }
  if (fromHash) sessionStorage.setItem("sw-secret", fromHash);
  // Keep the secret out of the address bar, history and screenshots.
  if (location.hash) history.replaceState(null, "", location.pathname);
  const secret = sessionStorage.getItem("sw-secret");
  if (!secret) { setStatus(t("status.noAccess")); return; }
  try {
    session = await Session.create(secret);
  } catch {
    sessionStorage.removeItem("sw-secret");
    setStatus(t("status.invalidQr"), "warn");
    return;
  }
  connect();
})();

// "Fertig": ends the session on the device, which then returns to Live-TV.
$("finish").addEventListener("click", async () => {
  if (!confirm(t("finish.confirm"))) return;
  await send({ t: "finish" });
  ended = true;
  sessionStorage.removeItem("sw-secret");
  $("finish").hidden = true;
  $("tabs").hidden = true;
  $("app").hidden = true;
  $("intro").hidden = false;
  $("intro").replaceChildren(el("h1", {}, t("common.done")),
    el("p", {}, t("finish.doneText")));
  setStatus(t("status.ended"));
});

// A new PIN or password, one step per page (like the digit pad): first numbers or text, for
// numbers then how many digits, then the entry and its repetition; OK sends it. [show] puts a
// step on the page; [context] (e.g. "PIN ändern") stands small above each step.
function newSecretFlow(show, context, onDone, cancel = null) {
  const head = (title) => [context ? el("p", { class: "pin-context" }, context) : null, el("h1", {}, title)];
  const tail = () => (cancel ? [el("button", { type: "button", class: "pin-cancel", onclick: cancel }, t("common.cancel"))] : []);
  const choice = (label, onclick) => el("button", { type: "button", class: "pin-choice", onclick }, label);
  const kind = () => show(...head(t("pin.kindQ")),
    el("div", { class: "pin-choices" }, choice(t("pin.kindDigits"), lengths), choice(t("pin.kindText"), text)),
    ...tail());
  const lengths = () => show(...head(t("pin.lengthQ")),
    el("div", { class: "pin-choices" },
      [4, 6, 8].map((n) => choice(t("pin.digits", n), () => digits(n))),
      choice(t("pin.lenCustom"), () => digits(null))),
    ...tail());
  const digits = (length) => {
    show(...head(t("pin.enterNew")), ...digitPad((first) => {
      show(...head(t("pin.repeatNew")), ...digitPad((second) => {
        if (first !== second) { toast(t("pin.mismatchBoth"), true); digits(length); return; }
        onDone(first);
      }, length, false), ...tail());
    }, length, false), ...tail());
  };
  const text = () => {
    show(...head(t("pw.enterNew")), passwordForm(t("pw.new"), (first) => {
      show(...head(t("pw.repeatNew")), passwordForm(t("pw.repeat"), (second) => {
        if (first !== second) { toast(t("pw.mismatch"), true); text(); return; }
        onDone(first);
      }), ...tail());
    }), ...tail());
  };
  kind();
}

// ---------- PIN only (from the PIN window on the TV) ----------
// Only a PIN field: the TV sends no settings; the PIN never appears on the TV screen. The TV
// goes from step to step (current PIN, then the new one) on the same connection.
function renderPinOnly() {
  setStatus(t("status.connected"), "ok");
  $("finish").hidden = true;
  $("tabs").hidden = true;
  $("app").hidden = true;
  $("intro").hidden = false;
  const show = (...children) => $("intro").replaceChildren(el("div", { class: "pin-sheet" }, ...children,
    el("p", { class: "hint" }, t("pin.hintInput"))));
  const sendPin = (pin) => send({ t: "pinEntry", pin });
  if (state.mode === "pinNew") { newSecretFlow(show, state.title, sendPin); return; }
  const head = [state.title ? el("p", { class: "pin-context" }, state.title) : null,
    el("h1", {}, state.password ? t("pw.enterCurrent") : t("pin.enterCurrent"))];
  if (state.password) show(...head, passwordForm(t("pw.label"), sendPin));
  else show(...head, ...digitPad(sendPin));
}

// A text field for a password (or a PIN typed with the keyboard).
function passwordForm(label, onSubmit, numeric = false) {
  const input = el("input", { type: "password", autocomplete: "off", inputmode: numeric ? "numeric" : "text", maxlength: "64" });
  const form = el("form", { class: "card" }, el("label", {}, label, input), el("button", { type: "submit", class: "primary" }, t("common.ok")));
  form.addEventListener("submit", (e) => {
    e.preventDefault();
    const value = input.value;
    if (!/^[^\x00-\x1f]{4,64}$/.test(value)) { toast(t("pw.min4"), true); return; }
    input.value = "";
    input.blur();
    onSubmit(value);
  });
  setTimeout(() => input.focus(), 0);
  return form;
}

// Settings protected by a PIN or password: unlock first (checked on the device).
function renderUnlock() {
  setStatus(t("status.connected"), "ok");
  $("finish").hidden = true;
  $("tabs").hidden = true;
  $("app").hidden = true;
  $("intro").hidden = false;
  // A PIN gets the large digit pad (the phone keyboard was too small); a password the keyboard.
  const entry = state.password
    ? [passwordForm(t("pw.label"), (pin) => send({ t: "pinEntry", pin }))]
    : digitPad((pin) => send({ t: "pinEntry", pin }));
  $("intro").replaceChildren(el("div", { class: "pin-sheet" },
    el("h1", {}, t("unlock.title")),
    el("p", { class: "hint" }, state.password ? t("unlock.hintPw") : t("unlock.hintPin")),
    ...entry));
}

// ---------- backup ----------
let backupChoice = null;
let backupImport = null;
let backupProtect = false;
let backupPw = ["", ""];
function downloadBackup(name, file) {
  const bytes = Uint8Array.from(atob(file), (c) => c.charCodeAt(0));
  const url = URL.createObjectURL(new Blob([bytes], { type: "application/octet-stream" }));
  const link = el("a", { href: url, download: name || "StreamWatch-Backup.swbackup" });
  document.body.append(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 10000);
  toast(t("backup.downloaded"));
  backupPw = ["", ""];
}
function partChoice(parts, chosen, onChange) {
  const labels = new Map((state.backupParts || []).map((p) => [p.value, p.label]));
  const all = parts.length > 0 && parts.every((p) => chosen.includes(p));
  return [
    el("div", { class: "row" }, el("span", { class: "label" }, el("b", {}, t("backup.all"))),
      switchButton(all, t("backup.all"), () => onChange(all ? [] : parts.slice()))),
    ...parts.map((p) => el("div", { class: "row" }, el("span", { class: "label" }, labels.get(p) || p),
      switchButton(chosen.includes(p), labels.get(p) || p,
        () => onChange(chosen.includes(p) ? chosen.filter((x) => x !== p) : [...chosen, p])))),
  ];
}
function renderBackup() {
  if (!state || !$("backup")) return;
  // While a field of this card is typed in, a new state from the device waits (keeps the keyboard open).
  const typing = document.activeElement;
  if (typing && typing.tagName === "INPUT" && typing.type === "password" && $("backup").contains(typing)) {
    typing.onblur = () => { typing.onblur = null; setTimeout(renderBackup, 0); };
    return;
  }
  const parts = (state.backupParts || []).map((p) => p.value);
  if (!parts.length) { $("backup").replaceChildren(el("p", { class: "hint" }, t("backup.unavailable"))); return; }
  if (!backupChoice) backupChoice = parts.slice();
  const fileInput = el("input", { type: "file", accept: ".swbackup,.json,application/octet-stream,application/json" });
  fileInput.addEventListener("change", () => {
    const file = fileInput.files && fileInput.files[0];
    if (!file) return;
    if (file.size > 270000) { toast(t("backup.tooBig"), true); return; }
    const reader = new FileReader();
    reader.onload = () => {
      const bytes = new Uint8Array(reader.result);
      let text = "";
      for (let i = 0; i < bytes.length; i += 8192) text += String.fromCharCode(...bytes.subarray(i, i + 8192));
      backupImport = { file: btoa(text), name: file.name };
      send({ t: "backupInspect", file: backupImport.file });
    };
    reader.readAsArrayBuffer(file);
  });
  const imported = backupImport && backupImport.info;
  // Optional password, as on the device. The fields are read on click, so typing never re-renders
  // (which would close the keyboard); the button follows the fields directly.
  const download = el("button", { class: "primary", onclick: () => {
    const password = backupProtect ? first.value : null;
    send(password ? { t: "backupCreate", parts: backupChoice, password } : { t: "backupCreate", parts: backupChoice });
  } }, t("backup.download"));
  const first = el("input", { type: "password", autocomplete: "new-password", maxlength: "64" });
  const second = el("input", { type: "password", autocomplete: "new-password", maxlength: "64" });
  first.value = backupPw[0];
  second.value = backupPw[1];
  const mismatch = el("p", { class: "hint error" }, t("pw.mismatch"));
  if (!state.backupPassword) backupProtect = false;
  const check = () => {
    backupPw = [first.value, second.value];
    const ready = !backupProtect || (first.value.length >= 8 && first.value === second.value);
    mismatch.hidden = !backupProtect || !second.value || first.value === second.value;
    download.disabled = !backupChoice.length || !ready;
  };
  first.addEventListener("input", check);
  second.addEventListener("input", check);
  check();
  // A protected file asks for its password before its parts are shown.
  const askFilePassword = () => {
    const input = el("input", { type: "password", autocomplete: "off", maxlength: "64" });
    const form = el("form", {}, el("label", {}, t("backup.pwNeeded"), input),
      el("button", { type: "submit", class: "primary" }, t("common.ok")));
    form.addEventListener("submit", (e) => {
      e.preventDefault();
      if (!input.value) return;
      backupImport.password = input.value;
      input.value = "";
      input.blur();
      send({ t: "backupInspect", file: backupImport.file, password: backupImport.password });
    });
    return form;
  };
  $("backup").replaceChildren(
    el("div", { class: "card" },
      el("h2", {}, t("backup.createTitle")),
      el("p", { class: "hint" }, t("backup.createHint")),
      ...partChoice(parts, backupChoice, (next) => { backupChoice = next; renderBackup(); }),
      // Smart home joins the backup later: shown greyed out until then.
      el("div", { class: "row disabled" }, el("span", { class: "label" }, t("backup.smartHomeSoon")),
        el("button", { class: "switch", role: "switch", "aria-checked": "false", disabled: true, "aria-label": t("backup.smartHomeSoon") })),
      // Only when the device can do it: an older app would save the file without protection.
      !state.backupPassword ? null : el("div", { class: "row" }, el("span", { class: "label" }, el("b", {}, t("backup.protect"))),
        switchButton(backupProtect, t("backup.protect"), () => { backupProtect = !backupProtect; renderBackup(); })),
      backupProtect ? [
        el("p", { class: "hint" }, t("backup.protectHint")),
        el("label", {}, t("backup.pwLabel"), first),
        el("label", {}, t("pw.repeat"), second),
        mismatch,
      ] : null,
      download),
    el("div", { class: "card" },
      el("h2", {}, t("backup.importTitle")),
      el("label", {}, t("backup.chooseFile"), fileInput),
      backupImport && backupImport.needsPassword && !imported ? askFilePassword() : null,
      imported ? [
        el("p", { class: "hint" }, imported.createdAt ? t("backup.info", imported.createdAt, imported.appVersion) : backupImport.name),
        ...partChoice(imported.backupParts, backupImport.parts, (next) => { backupImport.parts = next; renderBackup(); }),
        el("p", { class: "hint" }, t("backup.importHint")),
        el("button", { class: "primary", disabled: !backupImport.parts.length, onclick: () => {
          if (confirm(t("backup.importConfirm"))) send({ t: "backupRestore", file: backupImport.file, parts: backupImport.parts,
            ...(backupImport.password ? { password: backupImport.password } : {}) });
        } }, t("backup.importNow")),
      ] : null));
}

function pinResult(message) {
  if (message.ok) {
    sessionStorage.removeItem("sw-secret");
    $("intro").replaceChildren(el("h1", {}, state.mode === "pinNew" ? t("pin.set") : t("pin.confirmed")), el("p", {}, t("pin.closePage")));
    setStatus(t("common.done"));
  } else toast(message.message || t("pin.wrong"), true);
}
