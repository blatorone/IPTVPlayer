package com.iptvplayer.shared.ui

import com.iptvplayer.shared.data.*
import com.iptvplayer.shared.resources.*


import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource

enum class GuideSize(val label: org.jetbrains.compose.resources.StringResource, val factor: Float) {
    SMALL(Res.string.guide_size_small, 0.83f),
    MEDIUM(Res.string.guide_size_medium, 1f),
    LARGE(Res.string.guide_size_large, 1.2f),
    EXTRA_LARGE(Res.string.guide_size_extra_large, 1.4f);

    fun next() = entries[(ordinal + 1) % entries.size]
}

val GUIDE_VEIL_STRENGTHS = listOf(20, 30, 40, 50, 60)

/** The veil over the time already gone in the guide. */
enum class GuideVeil(val label: org.jetbrains.compose.resources.StringResource) {
    LINE_COLOR(Res.string.guide_veil_line_color),
    DARK(Res.string.guide_veil_dark),
    OFF(Res.string.subtitle_off);

    fun next() = entries[(ordinal + 1) % entries.size]
}

/** Colour of the "now" line in the guide; cyan stands out best next to a red accent. */
enum class GuideNowColor(val label: org.jetbrains.compose.resources.StringResource, val color: Color) {
    CYAN(Res.string.accent_cyan, Color(0xFF00E5FF)),
    TURQUOISE(Res.string.accent_turquoise, Color(0xFF1DE9B6)),
    YELLOW(Res.string.accent_yellow, Color(0xFFF5C451)),
    LIME(Res.string.accent_lime, Color(0xFFC6FF00)),
    ICE(Res.string.accent_ice, Color(0xFF81D4FA));

    fun next() = entries[(ordinal + 1) % entries.size]
}

data class GuideAppearance(
    val rowSize: GuideSize = GuideSize.MEDIUM,
    val textSize: GuideSize = GuideSize.MEDIUM,
    val previewSize: GuideSize = GuideSize.MEDIUM,
    val listWidth: GuideSize = GuideSize.MEDIUM,
    val showPreview: Boolean = true,
    val showNumbers: Boolean = true,
    val showLogos: Boolean = true,
    val showProgress: Boolean = true,
    val showSchedule: Boolean = true,
    val showDescription: Boolean = true,
    val keepChannelList: Boolean = false,
    val opacity: Int = 90,
    val closeSeconds: Int = 15,
    val nowColor: GuideNowColor = GuideNowColor.CYAN,
    val veil: GuideVeil = GuideVeil.LINE_COLOR,
    /** How strongly the veil darkens (percent). */
    val veilStrength: Int = 40
) {
}


enum class GuideAppearancePage(val label: org.jetbrains.compose.resources.StringResource) {
    GRID(Res.string.destination_guide),
    CHANNELS(Res.string.guide_channel_list_appearance)
}

@Composable
fun GuideAppearanceDialog(
    page: GuideAppearancePage,
    appearance: GuideAppearance,
    onChange: (GuideAppearance) -> Unit,
    onDismiss: () -> Unit
) {
    SettingsDialog(stringResource(page.label), onDismiss) {
                if (page == GuideAppearancePage.GRID) {
                    AppearanceSize(Res.string.guide_row_size, appearance.rowSize) { onChange(appearance.copy(rowSize = it)) }
                    AppearanceSize(Res.string.guide_text_size, appearance.textSize) { onChange(appearance.copy(textSize = it)) }
                    AppearanceSize(Res.string.guide_preview_size, appearance.previewSize) { onChange(appearance.copy(previewSize = it)) }
                    AppearanceToggle(Res.string.guide_preview_visible, appearance.showPreview) {
                        onChange(appearance.copy(showPreview = !appearance.showPreview))
                    }
                    AppearanceToggle(Res.string.guide_numbers_visible, appearance.showNumbers) {
                        onChange(appearance.copy(showNumbers = !appearance.showNumbers))
                    }
                    AppearanceToggle(Res.string.guide_logos_visible, appearance.showLogos) {
                        onChange(appearance.copy(showLogos = !appearance.showLogos))
                    }
                    SettingRow(stringResource(Res.string.guide_setting_value, stringResource(Res.string.guide_now_line_color),
                        stringResource(appearance.nowColor.label))) {
                        onChange(appearance.copy(nowColor = appearance.nowColor.next()))
                    }
                    SettingRow(stringResource(Res.string.guide_setting_value, stringResource(Res.string.guide_veil),
                        stringResource(appearance.veil.label))) {
                        onChange(appearance.copy(veil = appearance.veil.next()))
                    }
                    if (appearance.veil != GuideVeil.OFF) SettingRow(stringResource(Res.string.guide_setting_value,
                        stringResource(Res.string.guide_veil_strength), "${appearance.veilStrength} %")) {
                        val steps = GUIDE_VEIL_STRENGTHS
                        onChange(appearance.copy(veilStrength = steps[(steps.indexOf(appearance.veilStrength) + 1) % steps.size]))
                    }
                } else {
                    AppearanceSize(Res.string.guide_list_width, appearance.listWidth) { onChange(appearance.copy(listWidth = it)) }
                    AppearanceToggle(Res.string.guide_show_schedule, appearance.showSchedule) {
                        onChange(appearance.copy(showSchedule = !appearance.showSchedule))
                    }
                    AppearanceToggle(Res.string.guide_show_description, appearance.showDescription) {
                        onChange(appearance.copy(showDescription = !appearance.showDescription, showSchedule = true))
                    }
                    AppearanceToggle(Res.string.guide_show_progress, appearance.showProgress) {
                        onChange(appearance.copy(showProgress = !appearance.showProgress))
                    }
                    AppearanceToggle(Res.string.guide_keep_list, appearance.keepChannelList) {
                        onChange(appearance.copy(keepChannelList = !appearance.keepChannelList))
                    }
                    SettingRow(stringResource(Res.string.guide_opacity, appearance.opacity)) {
                        val steps = listOf(60, 70, 80, 90, 100)
                        onChange(appearance.copy(opacity = steps[(steps.indexOf(appearance.opacity) + 1) % steps.size]))
                    }
                    val timeout = if (appearance.closeSeconds == 0) stringResource(Res.string.guide_manual_close)
                        else stringResource(Res.string.guide_seconds, appearance.closeSeconds)
                    SettingRow(stringResource(Res.string.guide_auto_close, timeout)) {
                        val steps = listOf(0, 5, 10, 15, 30, 60)
                        onChange(appearance.copy(closeSeconds = steps[(steps.indexOf(appearance.closeSeconds) + 1) % steps.size]))
                    }
                }
    }
}

@Composable
private fun AppearanceSize(label: org.jetbrains.compose.resources.StringResource, size: GuideSize, onChange: (GuideSize) -> Unit) {
    SettingRow(stringResource(Res.string.guide_setting_value, stringResource(label), stringResource(size.label))) {
        onChange(size.next())
    }
}

@Composable
private fun AppearanceToggle(label: org.jetbrains.compose.resources.StringResource, enabled: Boolean, onClick: () -> Unit) {
    SettingRow(stringResource(label), selected = enabled, onClick = onClick)
}
