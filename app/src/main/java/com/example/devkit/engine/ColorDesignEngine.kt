package com.example.devkit.engine

import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

data class RgbColor(val r: Int, val g: Int, val b: Int) {
    val hex: String get() = String.format(Locale.US, "#%02X%02X%02X", r, g, b)
    val argbInt: Int get() = (0xFF shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)
}

data class HslColor(val h: Int, val s: Int, val l: Int) {
    val css: String get() = "hsl($h, $s%, $l%)"
}

data class ContrastEvaluation(
    val ratio: Double,
    val passAaNormal: Boolean,
    val passAaLarge: Boolean,
    val passAaaNormal: Boolean,
    val passAaaLarge: Boolean
)

object ColorDesignEngine {

    fun parseHex(raw: String): RgbColor? {
        val cleaned = raw.trim().removePrefix("#")
        val expanded = when (cleaned.length) {
            3 -> cleaned.map { "$it$it" }.joinToString("")
            6 -> cleaned
            8 -> cleaned.substring(2) // strip alpha
            else -> return null
        }
        return runCatching {
            val r = expanded.substring(0, 2).toInt(16)
            val g = expanded.substring(2, 4).toInt(16)
            val b = expanded.substring(4, 6).toInt(16)
            RgbColor(r, g, b)
        }.getOrNull()
    }

    fun rgbToHsl(rgb: RgbColor): HslColor {
        val rf = rgb.r / 255.0
        val gf = rgb.g / 255.0
        val bf = rgb.b / 255.0
        val max = maxOf(rf, gf, bf)
        val min = minOf(rf, gf, bf)
        val delta = max - min
        val l = (max + min) / 2.0
        val s = if (delta == 0.0) 0.0 else delta / (1.0 - abs(2.0 * l - 1.0))
        val hDeg = when {
            delta == 0.0 -> 0.0
            max == rf -> 60.0 * (((gf - bf) / delta) % 6.0)
            max == gf -> 60.0 * (((bf - rf) / delta) + 2.0)
            else -> 60.0 * (((rf - gf) / delta) + 4.0)
        }
        val normalizedH = ((hDeg % 360.0) + 360.0) % 360.0
        return HslColor(normalizedH.roundToInt() % 360, (s * 100).roundToInt(), (l * 100).roundToInt())
    }

    fun hslToRgb(h: Int, s: Int, l: Int): RgbColor {
        val hf = ((h % 360) + 360) % 360
        val sf = s.coerceIn(0, 100) / 100.0
        val lf = l.coerceIn(0, 100) / 100.0
        val c = (1.0 - abs(2.0 * lf - 1.0)) * sf
        val x = c * (1.0 - abs((hf / 60.0) % 2.0 - 1.0))
        val m = lf - c / 2.0
        val (r1, g1, b1) = when (hf) {
            in 0 until 60 -> Triple(c, x, 0.0)
            in 60 until 120 -> Triple(x, c, 0.0)
            in 120 until 180 -> Triple(0.0, c, x)
            in 180 until 240 -> Triple(0.0, x, c)
            in 240 until 300 -> Triple(x, 0.0, c)
            else -> Triple(c, 0.0, x)
        }
        return RgbColor(
            ((r1 + m) * 255).roundToInt().coerceIn(0, 255),
            ((g1 + m) * 255).roundToInt().coerceIn(0, 255),
            ((b1 + m) * 255).roundToInt().coerceIn(0, 255)
        )
    }

    private fun relativeLuminance(rgb: RgbColor): Double {
        fun channel(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(rgb.r) + 0.7152 * channel(rgb.g) + 0.0722 * channel(rgb.b)
    }

    fun contrastRatio(fg: RgbColor, bg: RgbColor): ContrastEvaluation {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        val ratio = (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
        return ContrastEvaluation(
            ratio = ratio,
            passAaNormal = ratio >= 4.5,
            passAaLarge = ratio >= 3.0,
            passAaaNormal = ratio >= 7.0,
            passAaaLarge = ratio >= 4.5
        )
    }

    fun generatePalette(seed: RgbColor): List<Pair<String, RgbColor>> {
        val hsl = rgbToHsl(seed)
        return listOf(
            "Base" to seed,
            "Tint +20%" to hslToRgb(hsl.h, hsl.s, (hsl.l + 20).coerceAtMost(95)),
            "Shade -20%" to hslToRgb(hsl.h, hsl.s, (hsl.l - 20).coerceAtLeast(8)),
            "Complement" to hslToRgb((hsl.h + 180) % 360, hsl.s, hsl.l),
            "Analogous" to hslToRgb((hsl.h + 30) % 360, hsl.s, hsl.l),
            "Triadic" to hslToRgb((hsl.h + 120) % 360, hsl.s, hsl.l)
        )
    }

    fun buildCssGradient(start: RgbColor, end: RgbColor, angleDeg: Int = 135): String =
        "background: linear-gradient(${angleDeg}deg, ${start.hex} 0%, ${end.hex} 100%);"

    fun buildCssBoxShadow(color: RgbColor, x: Int = 0, y: Int = 12, blur: Int = 32, alpha: Double = 0.35): String =
        String.format(Locale.US, "box-shadow: %dpx %dpx %dpx rgba(%d, %d, %d, %.2f);", x, y, blur, color.r, color.g, color.b, alpha)
}
