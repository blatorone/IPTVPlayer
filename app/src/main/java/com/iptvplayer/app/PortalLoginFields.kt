package com.iptvplayer.app

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.iptvplayer.shared.data.PortalLogin
import com.iptvplayer.shared.data.PortalLogins
import com.iptvplayer.shared.ui.SettingRow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * "Weitere Zugangsdaten (optional)" of a portal: user name, password, serial number, device ids.
 * Only some portals ask for them; folded away until opened.
 */
@Composable
internal fun PortalLoginFields(login: PortalLogin, onChange: (PortalLogin) -> Unit) {
    var open by remember { mutableStateOf(!login.isEmpty) }
    SettingRow(stringResource(R.string.portal_login_more), selected = open) { open = !open }
    if (!open) return
    Text(stringResource(R.string.portal_login_hint), style = MaterialTheme.typography.bodySmall)
    LoginField(login.login, R.string.portal_login_user) { onChange(login.copy(login = it)) }
    SecretField(login.password, { onChange(login.copy(password = it)) },
        stringResource(R.string.portal_login_password), Modifier.fillMaxWidth())
    LoginField(login.serial, R.string.portal_login_serial) { onChange(login.copy(serial = it)) }
    LoginField(login.deviceId, R.string.portal_login_device_id) { onChange(login.copy(deviceId = it)) }
    LoginField(login.deviceId2, R.string.portal_login_device_id2) { onChange(login.copy(deviceId2 = it)) }
    SourceExtraFields(login, onChange)
}

@Composable
private fun LoginField(value: String, label: Int, onChange: (String) -> Unit) {
    TvTyping(Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value, onValueChange = { onChange(it.trim().take(200)) }, singleLine = true,
            label = { Text(stringResource(label)) },
            keyboardActions = androidx.compose.foundation.text.KeyboardActions { finish() },
            modifier = fieldModifier
        )
    }
}

/** Keeps the access data of a portal (encrypted) so it signs in with them from now on. */
internal fun savePortalLogin(scope: CoroutineScope, storage: PortalStorage?, address: String, mac: String, login: PortalLogin) {
    val identity = runCatching { PortalLogins.identity(address, mac) }.getOrNull() ?: return
    PortalLogins.all = if (login.isEmpty) PortalLogins.all - identity else PortalLogins.all + (identity to login)
    scope.launch { runCatching { storage?.writePortalLogins(PortalLogins.all) } }
}

/** "Stalker-Portal", "Xtream" or "M3U": the kind of a new source; only its fields follow. */
@Composable
internal fun SourceKindChoice(kind: com.iptvplayer.shared.data.SourceKind, onRemote: (() -> Unit)? = null, onKind: (com.iptvplayer.shared.data.SourceKind) -> Unit) {
    androidx.compose.foundation.layout.Row(
        Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            com.iptvplayer.shared.data.SourceKind.STALKER to R.string.source_kind_stalker,
            com.iptvplayer.shared.data.SourceKind.XTREAM to R.string.source_kind_xtream,
            com.iptvplayer.shared.data.SourceKind.M3U to R.string.source_kind_m3u
        ).forEach { (entry, label) ->
            com.iptvplayer.shared.ui.MenuButton(stringResource(label), Modifier, selected = kind == entry) { onKind(entry) }
        }
        // Beside the kinds: everything on the phone (QR code, as usual).
        onRemote?.let { com.iptvplayer.shared.ui.MenuButton(stringResource(R.string.remote_setup_portal), Modifier, onClick = it) }
    }
}

/**
 * The fields of an Xtream account (server, user name, password) or an M3U playlist (link or a list on
 * the device). A pasted link with the access in it is split into the three Xtream fields.
 * [onSubmit] gets the saved address ("xtream+…", "m3u+…"), a fixed MAC and the access data.
 */
@Composable
internal fun OtherSourceEditor(
    kind: com.iptvplayer.shared.data.SourceKind,
    initialAddress: String,
    initialMac: String = "",
    onKind: (com.iptvplayer.shared.data.SourceKind) -> Unit,
    onSubmit: (address: String, mac: String, login: PortalLogin) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val known = remember(initialAddress) {
        if (com.iptvplayer.shared.data.sourceKind(initialAddress) == com.iptvplayer.shared.data.SourceKind.STALKER) null
        else com.iptvplayer.shared.data.sourceTarget(initialAddress)
    }
    var server by remember { mutableStateOf(known.takeIf { kind == com.iptvplayer.shared.data.SourceKind.XTREAM }.orEmpty()) }
    // Editing a saved Xtream source: its user name and password are filled in (kept encrypted).
    val saved = remember(initialAddress, initialMac) { runCatching { PortalLogins.of(initialAddress, initialMac) }.getOrNull() }
    var user by remember { mutableStateOf(saved?.login.orEmpty()) }
    var password by remember { mutableStateOf(saved?.password.orEmpty()) }
    var extra by remember { mutableStateOf(saved ?: PortalLogin()) }
    var link by remember { mutableStateOf(known.takeIf { kind == com.iptvplayer.shared.data.SourceKind.M3U }.orEmpty()) }
    // A link with user name and password in it (get.php?username=…): split into the Xtream fields.
    fun takeAccess(text: String): Boolean {
        val access = com.iptvplayer.shared.data.xtreamAccessOf(text) ?: return false
        server = access.server; user = access.user; password = access.password
        return true
    }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        // The list is kept in the app, so it still works when the original file is gone.
        val file = runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
            val directory = java.io.File(context.filesDir, "playlists").apply { mkdirs() }
            java.io.File(directory, com.iptvplayer.shared.data.sha256Hex(bytes).take(16) + ".m3u").also { it.writeBytes(bytes) }
        }.getOrNull() ?: return@rememberLauncherForActivityResult
        val address = "m3u+" + file.toURI().toString()
        onSubmit(address, com.iptvplayer.shared.data.sourcePseudoMac("m3u:$address"), extra)
    }
    if (kind == com.iptvplayer.shared.data.SourceKind.XTREAM) {
        Text(stringResource(R.string.xtream_hint), style = MaterialTheme.typography.bodySmall)
        LoginField(server, R.string.xtream_server) { if (!takeAccess(it)) server = it }
        LoginField(user, R.string.xtream_user) { user = it }
        SecretField(password, { password = it.trim() }, stringResource(R.string.xtream_password), Modifier.fillMaxWidth())
        SourceExtraFields(extra) { extra = it }
        val ready = server.startsWith("http", ignoreCase = true) && user.isNotBlank() && password.isNotBlank()
        com.iptvplayer.shared.ui.MenuButton(stringResource(R.string.source_add), Modifier.fillMaxWidth(), enabled = ready) {
            val base = server.trim().trimEnd('/').substringBefore("/player_api.php").substringBefore("/get.php")
            onSubmit("xtream+$base", com.iptvplayer.shared.data.sourcePseudoMac("xtream:$base:$user"), extra.copy(login = user, password = password))
        }
    } else {
        LoginField(link, R.string.m3u_url) { link = it }
        SourceExtraFields(extra) { extra = it }
        if (com.iptvplayer.shared.data.xtreamAccessOf(link) != null) {
            SettingRow(stringResource(R.string.m3u_is_xtream)) { takeAccess(link); onKind(com.iptvplayer.shared.data.SourceKind.XTREAM) }
        }
        com.iptvplayer.shared.ui.MenuButton(
            stringResource(R.string.source_add), Modifier.fillMaxWidth(), enabled = link.startsWith("http", ignoreCase = true)
        ) {
            val address = "m3u+" + link.trim()
            onSubmit(address, com.iptvplayer.shared.data.sourcePseudoMac("m3u:$address"), extra)
        }
        com.iptvplayer.shared.ui.MenuButton(stringResource(R.string.m3u_local), Modifier.fillMaxWidth()) {
            runCatching { picker.launch(arrayOf("*/*")) }
        }
    }
}

/**
 * Per source: where its guide comes from (the source itself or an own XMLTV address) and its own
 * User-Agent (empty: the general one).
 */
@Composable
internal fun SourceExtraFields(login: PortalLogin, onChange: (PortalLogin) -> Unit) {
    var external by remember { mutableStateOf(login.epgUrl.isNotBlank()) }
    Text(stringResource(R.string.source_epg), style = MaterialTheme.typography.bodySmall)
    androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        com.iptvplayer.shared.ui.MenuButton(stringResource(R.string.source_epg_portal), Modifier, selected = !external) {
            external = false
            onChange(login.copy(epgUrl = ""))
        }
        com.iptvplayer.shared.ui.MenuButton(stringResource(R.string.source_epg_external), Modifier, selected = external) { external = true }
    }
    if (external) LoginField(login.epgUrl, R.string.source_epg_url) { onChange(login.copy(epgUrl = it)) }
    LoginField(login.userAgent, R.string.user_agent_source) { onChange(login.copy(userAgent = it)) }
}
