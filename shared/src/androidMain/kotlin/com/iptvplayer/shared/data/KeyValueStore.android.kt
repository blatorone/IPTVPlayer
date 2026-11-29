package com.iptvplayer.shared.data

import android.content.SharedPreferences

actual class KeyValueStore(val preferences: SharedPreferences) {
    actual fun getString(key: String, fallback: String?): String? = preferences.getString(key, fallback)
    actual fun getStringSet(key: String, fallback: Set<String>?): Set<String>? = preferences.getStringSet(key, fallback)
    actual fun getBoolean(key: String, fallback: Boolean): Boolean = preferences.getBoolean(key, fallback)
    actual fun getInt(key: String, fallback: Int): Int = preferences.getInt(key, fallback)
    actual fun getLong(key: String, fallback: Long): Long = preferences.getLong(key, fallback)
    actual fun getFloat(key: String, fallback: Float): Float = preferences.getFloat(key, fallback)
    actual fun contains(key: String): Boolean = preferences.contains(key)
    actual fun edit(block: KeyValueEditor.() -> Unit) {
        // Like androidx.core edit { }: all changes, then apply() in the background.
        val editor = preferences.edit()
        object : KeyValueEditor {
                override fun putString(key: String, value: String?) { editor.putString(key, value) }
                override fun putStringSet(key: String, value: Set<String>?) { editor.putStringSet(key, value) }
                override fun putBoolean(key: String, value: Boolean) { editor.putBoolean(key, value) }
                override fun putInt(key: String, value: Int) { editor.putInt(key, value) }
                override fun putLong(key: String, value: Long) { editor.putLong(key, value) }
                override fun putFloat(key: String, value: Float) { editor.putFloat(key, value) }
                override fun remove(key: String) { editor.remove(key) }
        }.block()
        editor.apply()
    }
}
