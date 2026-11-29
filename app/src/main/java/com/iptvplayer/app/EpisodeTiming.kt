package com.iptvplayer.app

import com.iptvplayer.shared.data.*

import com.iptvplayer.shared.ui.*

import org.json.JSONObject

internal fun JSONObject.episodeTiming(): EpisodeTiming {
    fun position(vararg fields: String): Long? {
        val containers = listOfNotNull(optJSONObject("markers"), this, optJSONObject("info"))
        for (field in fields) for (container in containers) {
            val ms = container.optDouble("${field}_ms")
            if (ms.isFinite() && ms in 0.0..86_400_000.0) return ms.toLong()
            val seconds = container.optDouble(field)
            if (seconds.isFinite() && seconds in 0.0..86_400.0) return (seconds * 1_000).toLong()
        }
        return null
    }
    return EpisodeTiming(
        position("intro_start", "intro_start_seconds"),
        position("intro_end", "intro_end_seconds"),
        position("credits_start", "outro_start")
    )
}


/** Preference key of the credits marker measured for one episode (by its media id, hashed). */
internal fun creditsMarkerKey(mediaId: String): String = "credits_marker:" +
    java.security.MessageDigest.getInstance("SHA-256").digest(mediaId.encodeToByteArray()).joinToString("") { "%02x".format(it) }
