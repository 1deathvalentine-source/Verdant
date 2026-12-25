package com.example.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.toArgb
import kotlin.math.abs

enum class LauncherIconAlias(val className: String, val themeId: String) {
    EMERALD("com.example.LauncherEmerald", "emerald_black"),
    ORANGE("com.example.LauncherOrange", "orange_black"),
    PURPLE("com.example.LauncherPurple", "purple_black"),
    BLUE("com.example.LauncherBlue", "blue_black"),
    CRIMSON("com.example.LauncherCrimson", "crimson_black"),
    WHITE("com.example.LauncherWhite", "white_black"),
    AMOLED("com.example.LauncherAmoled", "amoled_emerald")
}

object AppIconSwitcher {

    fun syncForTheme(context: Context, theme: VerdantThemeConfig) {
        val target = resolveAlias(theme)
        val pm = context.packageManager
        val pkg = context.packageName

        val targetComponent = ComponentName(pkg, target.className)
        val currentState = runCatching { pm.getComponentEnabledSetting(targetComponent) }
            .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)

        val alreadyActive = currentState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
            (currentState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && target == LauncherIconAlias.EMERALD)

        if (alreadyActive && LauncherIconAlias.entries.all { alias ->
                if (alias == target) true else {
                    val s = runCatching { pm.getComponentEnabledSetting(ComponentName(pkg, alias.className)) }
                        .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
                    s == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
                        (s == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && alias != LauncherIconAlias.EMERALD)
                }
            }
        ) {
            return
        }

        // Enable target alias first so there is never a moment with zero launcher icons
        runCatching {
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        }

        LauncherIconAlias.entries.forEach { alias ->
            if (alias != target) {
                runCatching {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, alias.className),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
        }
    }

    private fun resolveAlias(theme: VerdantThemeConfig): LauncherIconAlias {
        LauncherIconAlias.entries.firstOrNull { it.themeId == theme.id }?.let { return it }

        // For custom themes: map accent HSV & background luminance to the closest launcher icon
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(theme.accent.toArgb(), hsv)
        val hue = hsv[0]
        val sat = hsv[1]
        val isPureBlack = theme.backgroundHex == 0xFF000000L

        if (sat < 0.16f) return LauncherIconAlias.WHITE

        return when {
            hue in 75f..170f -> if (isPureBlack) LauncherIconAlias.AMOLED else LauncherIconAlias.EMERALD
            hue in 15f..75f -> LauncherIconAlias.ORANGE
            hue in 170f..255f -> LauncherIconAlias.BLUE
            hue in 255f..325f -> LauncherIconAlias.PURPLE
            abs(hue - 360f) < 35f || hue < 15f -> LauncherIconAlias.CRIMSON
            else -> LauncherIconAlias.EMERALD
        }
    }
}
