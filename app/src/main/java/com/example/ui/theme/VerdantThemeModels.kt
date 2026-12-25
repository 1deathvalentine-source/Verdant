package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class VerdantThemeConfig(
    val id: String,
    val name: String,
    val backgroundHex: Long,
    val secondaryBackgroundHex: Long,
    val elevatedSurfaceHex: Long,
    val accentHex: Long,
    val secondaryAccentHex: Long,
    val textPrimaryHex: Long,
    val textSecondaryHex: Long,
    val gradientEnabled: Boolean = true,
    val gradientEndHex: Long = backgroundHex,
    val isCustom: Boolean = false
) {
    val background: Color get() = Color(backgroundHex)
    val secondaryBackground: Color get() = Color(secondaryBackgroundHex)
    val elevatedSurface: Color get() = Color(elevatedSurfaceHex)
    val accent: Color get() = Color(accentHex)
    val secondaryAccent: Color get() = Color(secondaryAccentHex)
    val textPrimary: Color get() = Color(textPrimaryHex)
    val textSecondary: Color get() = Color(textSecondaryHex)
    val gradientEnd: Color get() = Color(gradientEndHex)

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("backgroundHex", backgroundHex)
        put("secondaryBackgroundHex", secondaryBackgroundHex)
        put("elevatedSurfaceHex", elevatedSurfaceHex)
        put("accentHex", accentHex)
        put("secondaryAccentHex", secondaryAccentHex)
        put("textPrimaryHex", textPrimaryHex)
        put("textSecondaryHex", textSecondaryHex)
        put("gradientEnabled", gradientEnabled)
        put("gradientEndHex", gradientEndHex)
        put("isCustom", isCustom)
    }

    companion object {
        fun fromJson(obj: JSONObject): VerdantThemeConfig = VerdantThemeConfig(
            id = obj.optString("id", "custom_${System.currentTimeMillis()}"),
            name = obj.optString("name", "Моя тема"),
            backgroundHex = obj.optLong("backgroundHex", 0xFF080A09),
            secondaryBackgroundHex = obj.optLong("secondaryBackgroundHex", 0xFF101410),
            elevatedSurfaceHex = obj.optLong("elevatedSurfaceHex", 0xFF181E19),
            accentHex = obj.optLong("accentHex", 0xFF20E879),
            secondaryAccentHex = obj.optLong("secondaryAccentHex", 0xFF13B85C),
            textPrimaryHex = obj.optLong("textPrimaryHex", 0xFFFFFFFF),
            textSecondaryHex = obj.optLong("textSecondaryHex", 0xFFA0AAA3),
            gradientEnabled = obj.optBoolean("gradientEnabled", true),
            gradientEndHex = obj.optLong("gradientEndHex", 0xFF0D1D14),
            isCustom = obj.optBoolean("isCustom", true)
        )

        fun listToJsonString(themes: List<VerdantThemeConfig>): String {
            val array = JSONArray()
            themes.forEach { array.put(it.toJson()) }
            return array.toString()
        }

        fun listFromJsonString(json: String): List<VerdantThemeConfig> {
            if (json.isBlank()) return emptyList()
            return try {
                val array = JSONArray(json)
                buildList {
                    for (i in 0 until array.length()) {
                        add(fromJson(array.getJSONObject(i)))
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

object VerdantPresets {
    val EmeraldBlack = VerdantThemeConfig(
        id = "emerald_black",
        name = "Изумруд и обсидиан",
        backgroundHex = 0xFF080A09,
        secondaryBackgroundHex = 0xFF101410,
        elevatedSurfaceHex = 0xFF171E18,
        accentHex = 0xFF20E879,
        secondaryAccentHex = 0xFF13B85C,
        textPrimaryHex = 0xFFFFFFFF,
        textSecondaryHex = 0xFFA0AAA3,
        gradientEnabled = true,
        gradientEndHex = 0xFF0D2115,
        isCustom = false
    )

    val OrangeBlack = VerdantThemeConfig(
        id = "orange_black",
        name = "Янтарный винил",
        backgroundHex = 0xFF0B0907,
        secondaryBackgroundHex = 0xFF16110D,
        elevatedSurfaceHex = 0xFF211811,
        accentHex = 0xFFFF8A2B,
        secondaryAccentHex = 0xFFD96514,
        textPrimaryHex = 0xFFFFFFFF,
        textSecondaryHex = 0xFFB0A399,
        gradientEnabled = true,
        gradientEndHex = 0xFF24140A,
        isCustom = false
    )

    val PurpleBlack = VerdantThemeConfig(
        id = "purple_black",
        name = "Аметист",
        backgroundHex = 0xFF0A080E,
        secondaryBackgroundHex = 0xFF14101C,
        elevatedSurfaceHex = 0xFF1F182B,
        accentHex = 0xFFB06BFF,
        secondaryAccentHex = 0xFF7F3FE0,
        textPrimaryHex = 0xFFFFFFFF,
        textSecondaryHex = 0xFFA79EB5,
        gradientEnabled = true,
        gradientEndHex = 0xFF1D1230,
        isCustom = false
    )

    val BlueBlack = VerdantThemeConfig(
        id = "blue_black",
        name = "Кобальт",
        backgroundHex = 0xFF070A0E,
        secondaryBackgroundHex = 0xFF0E141D,
        elevatedSurfaceHex = 0xFF161F2D,
        accentHex = 0xFF3FA2FF,
        secondaryAccentHex = 0xFF1F7AD6,
        textPrimaryHex = 0xFFFFFFFF,
        textSecondaryHex = 0xFF9BA8B8,
        gradientEnabled = true,
        gradientEndHex = 0xFF0C1C30,
        isCustom = false
    )

    val CrimsonBlack = VerdantThemeConfig(
        id = "crimson_black",
        name = "Кармин",
        backgroundHex = 0xFF0C0708,
        secondaryBackgroundHex = 0xFF170E11,
        elevatedSurfaceHex = 0xFF241419,
        accentHex = 0xFFFF4567,
        secondaryAccentHex = 0xFFD42449,
        textPrimaryHex = 0xFFFFFFFF,
        textSecondaryHex = 0xFFB39EA4,
        gradientEnabled = true,
        gradientEndHex = 0xFF290E16,
        isCustom = false
    )

    val WhiteBlack = VerdantThemeConfig(
        id = "white_black",
        name = "Монохром",
        backgroundHex = 0xFF090909,
        secondaryBackgroundHex = 0xFF131313,
        elevatedSurfaceHex = 0xFF1D1D1D,
        accentHex = 0xFFF4F6F5,
        secondaryAccentHex = 0xFFC5CBC7,
        textPrimaryHex = 0xFFFFFFFF,
        textSecondaryHex = 0xFFA3A7A4,
        gradientEnabled = true,
        gradientEndHex = 0xFF1A1C1B,
        isCustom = false
    )

    val AmoledEmerald = VerdantThemeConfig(
        id = "amoled_emerald",
        name = "AMOLED Изумруд",
        backgroundHex = 0xFF000000,
        secondaryBackgroundHex = 0xFF070A08,
        elevatedSurfaceHex = 0xFF0F1611,
        accentHex = 0xFF20E879,
        secondaryAccentHex = 0xFF0FB359,
        textPrimaryHex = 0xFFFFFFFF,
        textSecondaryHex = 0xFF94A198,
        gradientEnabled = false,
        gradientEndHex = 0xFF000000,
        isCustom = false
    )

    val all: List<VerdantThemeConfig> = listOf(
        EmeraldBlack,
        OrangeBlack,
        PurpleBlack,
        BlueBlack,
        CrimsonBlack,
        WhiteBlack,
        AmoledEmerald
    )

    fun byId(id: String, customThemes: List<VerdantThemeConfig>): VerdantThemeConfig {
        return all.find { it.id == id }
            ?: customThemes.find { it.id == id }
            ?: EmeraldBlack
    }
}

fun Color.toUnsignedArgbLong(): Long = toArgb().toLong() and 0xFFFFFFFFL

fun Color.toHexString(): String = String.format("#%06X", toArgb() and 0xFFFFFF)
