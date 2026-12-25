package uz.ekranoquvchi.mvp.content

import kotlin.math.max
import kotlin.math.min

/**
 * Rang va yorug'lik so'zlari (v45): kamera bilan "rang va yorug'lik", rasmni internetsiz tasvirlash.
 * Tarmoqsiz, Android'siz: oddiy JVM'da sinaladi. Ranglar nomi taxminiy: lingvist bilan tasdiqlanishi kerak.
 */
object ColorNames {
    /** ARGB yoki RGB butun son uchun o'zbekcha rang nomi (masalan, "to'q yashil"). */
    fun name(rgb: Int): String {
        val r = (rgb shr 16) and 0xFF
        val g = (rgb shr 8) and 0xFF
        val b = rgb and 0xFF
        val mx = max(r, max(g, b))
        val mn = min(r, min(g, b))
        val v = mx / 255.0
        val d = (mx - mn).toDouble()
        val s = if (mx == 0) 0.0 else d / mx
        var h = 0.0
        if (d > 0.0) {
            h = when (mx) {
                r -> ((g - b) / d) % 6.0
                g -> (b - r) / d + 2.0
                else -> (r - g) / d + 4.0
            } * 60.0
            if (h < 0.0) h += 360.0
        }
        return describe(h, s, v)
    }

    private fun describe(h: Double, s: Double, v: Double): String {
        if (v < 0.14) return "qora"
        if (s < 0.10) {
            return when {
                v > 0.88 -> "oq"
                v > 0.62 -> "och kulrang"
                v > 0.30 -> "kulrang"
                else -> "to'q kulrang"
            }
        }
        val dark = v < 0.42
        val light = s < 0.5 && v > 0.85
        val base: String
        var allowModifier = true
        when {
            h < 15.0 || h >= 345.0 -> {
                if (s < 0.45 && v > 0.8) {
                    base = "pushti"
                    allowModifier = false
                } else {
                    base = "qizil"
                }
            }
            h < 40.0 -> {
                if (v < 0.65) {
                    base = "jigarrang"
                    allowModifier = false
                } else {
                    base = "zarg'aldoq"
                }
            }
            h < 70.0 -> {
                if (v < 0.6) {
                    base = if (h < 55.0) "jigarrang" else "zaytun rang"
                    allowModifier = false
                } else {
                    base = "sariq"
                }
            }
            h < 95.0 -> base = "sariq-yashil"
            h < 160.0 -> base = "yashil"
            h < 185.0 -> base = "firuza"
            h < 215.0 -> base = "havorang"
            h < 255.0 -> base = "ko'k"
            h < 315.0 -> base = "binafsha"
            else -> base = "pushti"
        }
        if (!allowModifier) return base
        return when {
            dark -> "to'q $base"
            light -> "och $base"
            else -> base
        }
    }

    /** O'rtacha yorqinlik 0..255 (Rec. 601). */
    fun meanLuma(rgbs: IntArray): Double {
        if (rgbs.isEmpty()) return 0.0
        var sum = 0.0
        for (p in rgbs) {
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            sum += 0.299 * r + 0.587 * g + 0.114 * b
        }
        return sum / rgbs.size
    }

    /** Suratning yorug'lik darajasi so'z bilan. */
    fun lightWord(luma: Double): String = when {
        luma < 25.0 -> "juda qorong'i"
        luma < 60.0 -> "qorong'i"
        luma < 120.0 -> "o'rtacha yorug'"
        luma < 200.0 -> "yorug'"
        else -> "juda yorug'"
    }

    /** Eng ko'p uchragan ranglar (kamida 12% joy egallaganlari), ko'pdan kamga. */
    fun dominant(rgbs: IntArray, limit: Int = 2): List<String> {
        if (rgbs.isEmpty()) return emptyList()
        val counts = LinkedHashMap<String, Int>()
        for (p in rgbs) {
            val n = name(p)
            counts[n] = (counts[n] ?: 0) + 1
        }
        val need = rgbs.size * 12 / 100
        return counts.entries
            .filter { it.value >= max(1, need) }
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key }
    }

    /** Yorug'lik sensori (lyuks) bo'yicha so'z. */
    fun luxWord(lux: Float): String = when {
        lux < 3f -> "qorong'i"
        lux < 50f -> "xira yorug'lik"
        lux < 300f -> "xona yorug'ligi, o'qish uchun yetarli"
        lux < 2000f -> "yorug'"
        lux < 20000f -> "juda yorug', ehtimol ko'cha"
        else -> "quyosh nuri"
    }
}
