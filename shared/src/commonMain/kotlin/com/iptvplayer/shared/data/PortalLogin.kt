package com.iptvplayer.shared.data

/**
 * Optional access data of a portal, besides address and MAC. Some portals ask for them:
 * - [login] and [password]: portals with an account ("stb do_auth" after the handshake).
 * - [serial]: the serial number of the set-top box the subscription is bound to ("sn").
 * - [deviceId] and [deviceId2]: the device ids of that box ("device_id", "device_id2").
 * Empty fields are simply not sent.
 */
class PortalLogin(
    val login: String = "",
    val password: String = "",
    val serial: String = "",
    val deviceId: String = "",
    val deviceId2: String = "",
    /** Name the app sends to this source's servers (empty: the general one). */
    val userAgent: String = "",
    /** Guide of this source from an XMLTV address instead of the source itself (empty: from the source). */
    val epgUrl: String = ""
) {
    val isEmpty: Boolean get() = login.isBlank() && password.isBlank() && serial.isBlank() && deviceId.isBlank() &&
        deviceId2.isBlank() && userAgent.isBlank() && epgUrl.isBlank()

    fun copy(
        login: String = this.login, password: String = this.password, serial: String = this.serial,
        deviceId: String = this.deviceId, deviceId2: String = this.deviceId2, userAgent: String = this.userAgent,
        epgUrl: String = this.epgUrl
    ) = PortalLogin(login, password, serial, deviceId, deviceId2, userAgent, epgUrl)

    fun encode(): String = JSONObject().apply {
        if (login.isNotBlank()) put("login", login)
        if (password.isNotBlank()) put("password", password)
        if (serial.isNotBlank()) put("serial", serial)
        if (deviceId.isNotBlank()) put("deviceId", deviceId)
        if (deviceId2.isNotBlank()) put("deviceId2", deviceId2)
        if (userAgent.isNotBlank()) put("userAgent", userAgent)
        if (epgUrl.isNotBlank()) put("epgUrl", epgUrl)
    }.toString()

    companion object {
        fun decode(text: String): PortalLogin = runCatching {
            val json = JSONObject(text)
            PortalLogin(
                json.optString("login"), json.optString("password"), json.optString("serial"),
                json.optString("deviceId"), json.optString("deviceId2"), json.optString("userAgent"), json.optString("epgUrl")
            )
        }.getOrDefault(PortalLogin())
    }
}

/**
 * The optional access data of all portals, by portal identity (address and MAC, like
 * SavedPortal.identity). The apps fill it from their encrypted storage; StalkerPortal reads it
 * when it signs in.
 */
object PortalLogins {
    @kotlin.concurrent.Volatile
    var all: Map<String, PortalLogin> = emptyMap()

    fun identity(address: String, mac: String): String =
        sha256Hex("$address\n${normalizePortalMac(mac)}".encodeToByteArray())

    fun of(address: String, mac: String): PortalLogin? = all[identity(address, mac)]?.takeUnless { it.isEmpty }
}

/**
 * The User-Agent each request carries: the one of its source (by host), else the general one; null keeps
 * the default. Sources register their hosts when they sign in or hand out a stream link.
 */
object UserAgents {
    @kotlin.concurrent.Volatile
    var general: String = ""
    private val byHost = HashMap<String, String>()

    fun register(url: String, agent: String?) {
        val host = runCatching { portalUriOrNull(url)?.host?.lowercase() }.getOrNull() ?: return
        synchronizedBlock(byHost) { if (agent.isNullOrBlank()) byHost.remove(host) else byHost[host] = agent }
    }

    fun forUrl(url: String): String? {
        val host = runCatching { portalUriOrNull(url)?.host?.lowercase() }.getOrNull()
        return host?.let { synchronizedBlock(byHost) { byHost[it] } } ?: general.takeIf { it.isNotBlank() }
    }
}
