package com.iptvplayer.app

import com.iptvplayer.shared.data.*

import com.iptvplayer.shared.ui.*

import org.json.JSONObject


/** Preference key of the credits marker measured for one episode (by its media id, hashed). */
internal fun creditsMarkerKey(mediaId: String): String = "credits_marker:" +
    java.security.MessageDigest.getInstance("SHA-256").digest(mediaId.encodeToByteArray()).joinToString("") { "%02x".format(it) }
