package com.iptvplayer.app

import com.iptvplayer.shared.data.*
import com.iptvplayer.shared.ui.*
import android.content.SharedPreferences
import androidx.core.content.edit

// The guide appearance is saved in the app's preferences (moved from GuideAppearance.kt, which is shared now).

internal fun GuideAppearance.save(preferences: SharedPreferences?) {
    preferences?.edit {
        putString("guide_row_size", rowSize.name)
        putString("guide_text_size", textSize.name)
        putString("guide_preview_size", previewSize.name)
        putString("guide_list_width", listWidth.name)
        putBoolean("guide_preview_visible", showPreview)
        putBoolean("guide_numbers", showNumbers)
        putBoolean("guide_logos", showLogos)
        putBoolean("guide_progress", showProgress)
        putBoolean("guide_schedule", showSchedule)
        putBoolean("guide_description", showDescription)
        putBoolean("guide_keep_list", keepChannelList)
        putInt("guide_opacity", opacity)
        putInt("guide_close_seconds", closeSeconds)
        putString("guide_now_color", nowColor.name)
        putString("guide_veil", veil.name)
        putInt("guide_veil_strength", veilStrength)
    }
}

internal fun readGuideAppearance(preferences: SharedPreferences?): GuideAppearance {
    fun size(key: String): GuideSize =
        GuideSize.entries.firstOrNull { it.name == preferences?.getString(key, null) } ?: GuideSize.MEDIUM
    fun enabled(key: String, default: Boolean = true) = preferences?.getBoolean(key, default) ?: default
    return GuideAppearance(
        size("guide_row_size"), size("guide_text_size"), size("guide_preview_size"), size("guide_list_width"),
        enabled("guide_preview_visible"), enabled("guide_numbers"), enabled("guide_logos"),
        enabled("guide_progress"), enabled("guide_schedule"), enabled("guide_description"),
        enabled("guide_keep_list", false),
        preferences?.getInt("guide_opacity", 90)?.coerceIn(60, 100) ?: 90,
        preferences?.getInt("guide_close_seconds", 15)?.coerceIn(0, 60) ?: 15,
        GuideNowColor.entries.firstOrNull { it.name == preferences?.getString("guide_now_color", null) } ?: GuideNowColor.CYAN,
        GuideVeil.entries.firstOrNull { it.name == preferences?.getString("guide_veil", null) } ?: GuideVeil.LINE_COLOR,
        (preferences?.getInt("guide_veil_strength", 40) ?: 40).takeIf { it in GUIDE_VEIL_STRENGTHS } ?: 40
    )
}
