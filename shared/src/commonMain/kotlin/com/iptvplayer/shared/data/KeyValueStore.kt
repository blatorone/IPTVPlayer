package com.iptvplayer.shared.data

// A named settings file: SharedPreferences on Android (the same files as always, so no setting is
// lost), UserDefaults on iOS.

expect class KeyValueStore {
    fun getString(key: String, fallback: String?): String?
    fun getStringSet(key: String, fallback: Set<String>?): Set<String>?
    fun getBoolean(key: String, fallback: Boolean): Boolean
    fun getInt(key: String, fallback: Int): Int
    fun getLong(key: String, fallback: Long): Long
    fun getFloat(key: String, fallback: Float): Float
    fun contains(key: String): Boolean
    /** Changes saved together in the background (SharedPreferences.edit { … } on Android). */
    fun edit(block: KeyValueEditor.() -> Unit)
}

interface KeyValueEditor {
    fun putString(key: String, value: String?)
    fun putStringSet(key: String, value: Set<String>?)
    fun putBoolean(key: String, value: Boolean)
    fun putInt(key: String, value: Int)
    fun putLong(key: String, value: Long)
    fun putFloat(key: String, value: Float)
    fun remove(key: String)
}
