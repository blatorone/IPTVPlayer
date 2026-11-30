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
    val deviceId2: String = ""
) {
    val isEmpty: Boolean get() = login.isBlank() && password.isBlank() && serial.isBlank() && deviceId.isBlank() && deviceId2.isBlank()

    fun encode(): String = JSONObject().apply {
        if (login.isNotBlank()) put("login", login)
        if (password.isNotBlank()) put("password", password)
        if (serial.isNotBlank()) put("serial", serial)
        if (deviceId.isNotBlank()) put("deviceId", deviceId)
        if (deviceId2.isNotBlank()) put("deviceId2", deviceId2)
    }.toString()

    companion object {
        fun decode(text: String): PortalLogin = runCatching {
            val json = JSONObject(text)
            PortalLogin(
                json.optString("login"), json.optString("password"), json.optString("serial"),
                json.optString("deviceId"), json.optString("deviceId2")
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
