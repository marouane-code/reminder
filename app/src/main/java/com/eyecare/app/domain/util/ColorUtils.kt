package com.eyecare.app.domain.util

import androidx.compose.ui.graphics.Color
import kotlin.math.pow

object ColorUtils {
    val defaultPaletteHex: List<String> = listOf(
        "#0D7C7B", // Ophthalmic Teal
        "#1E88E5", // Clear Azure
        "#00897B", // Medical Emerald
        "#3949AB", // Calm Indigo
        "#5E35B1", // Soft Violet
        "#D81B60", // Rose Berry
        "#E53935", // Coral Red
        "#FB8C00", // Warm Amber
        "#F9A825", // Sun Gold
        "#43A047", // Fresh Green
        "#00ACC1", // Aqua Cyan
        "#546E7A"  // Slate Blue
    )

    fun parseHexColor(hex: String, fallback: Color = Color(0xFF0D7C7B)): Color {
        val cleaned = hex.trim().removePrefix("#")
        val value = when (cleaned.length) {
            6 -> cleaned.toLongOrNull(16)?.or(0xFF000000L)
            8 -> cleaned.toLongOrNull(16)
            else -> null
        } ?: return fallback
        return Color(value)
    }

    fun parseHexToInt(hex: String, fallback: Int = 0xFF0D7C7B.toInt()): Int {
        val cleaned = hex.trim().removePrefix("#")
        val value = when (cleaned.length) {
            6 -> cleaned.toLongOrNull(16)?.or(0xFF000000L)
            8 -> cleaned.toLongOrNull(16)
            else -> null
        } ?: return fallback
        return value.toInt()
    }

    fun colorToHex(color: Color): String {
        val r = (color.red * 255f).toInt().coerceIn(0, 255)
        val g = (color.green * 255f).toInt().coerceIn(0, 255)
        val b = (color.blue * 255f).toInt().coerceIn(0, 255)
        return String.format("#%02X%02X%02X", r, g, b)
    }

    fun isValidHex(hex: String): Boolean {
        val cleaned = hex.trim().removePrefix("#")
        return (cleaned.length == 6 || cleaned.length == 8) && cleaned.all {
            it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F'
        }
    }

    /**
     * Returns crisp black or white foreground color based on WCAG relative luminance.
     */
    fun contentColorFor(background: Color): Color {
        fun channel(c: Float): Double {
            val d = c.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        val luminance = 0.2126 * channel(background.red) +
            0.7152 * channel(background.green) +
            0.0722 * channel(background.blue)
        return if (luminance > 0.45) Color(0xFF102027) else Color.White
    }
}
