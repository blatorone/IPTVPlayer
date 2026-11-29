package com.iptvplayer.shared.data

import platform.Foundation.NSUserDefaults

/** UserDefaults with the file name as prefix ("catalog_visibility.hidden_channels"). */
actual class KeyValueStore(private val name: String) {
    private val defaults = NSUserDefaults.standardUserDefaults
    private fun full(key: String) = "$name.$key"

    actual fun getString(key: String, fallback: String?): String? = defaults.stringForKey(full(key)) ?: fallback
    actual fun getStringSet(key: String, fallback: Set<String>?): Set<String>? =
        defaults.stringArrayForKey(full(key))?.filterIsInstance<String>()?.toSet() ?: fallback
    actual fun getBoolean(key: String, fallback: Boolean): Boolean = if (contains(key)) defaults.boolForKey(full(key)) else fallback
    actual fun getInt(key: String, fallback: Int): Int = if (contains(key)) defaults.integerForKey(full(key)).toInt() else fallback
    actual fun getLong(key: String, fallback: Long): Long = if (contains(key)) defaults.integerForKey(full(key)) else fallback
    actual fun getFloat(key: String, fallback: Float): Float = if (contains(key)) defaults.floatForKey(full(key)) else fallback
    actual fun contains(key: String): Boolean = defaults.objectForKey(full(key)) != null
    actual fun edit(block: KeyValueEditor.() -> Unit) {
        object : KeyValueEditor {
            override fun putString(key: String, value: String?) {
                if (value == null) defaults.removeObjectForKey(full(key)) else defaults.setObject(value, full(key))
            }
            override fun putStringSet(key: String, value: Set<String>?) {
                if (value == null) defaults.removeObjectForKey(full(key)) else defaults.setObject(value.toList(), full(key))
            }
            override fun putBoolean(key: String, value: Boolean) = defaults.setBool(value, full(key))
            override fun putInt(key: String, value: Int) = defaults.setInteger(value.toLong(), full(key))
            override fun putLong(key: String, value: Long) = defaults.setInteger(value, full(key))
            override fun putFloat(key: String, value: Float) = defaults.setFloat(value, full(key))
            override fun remove(key: String) = defaults.removeObjectForKey(full(key))
        }.block()
    }
}
