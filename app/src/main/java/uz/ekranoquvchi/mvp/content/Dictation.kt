package uz.ekranoquvchi.mvp.content

import java.util.Locale

/**
 * Ovozli yozish yordamchilari (v45): aytilgan matnni matn maydoniga qo'shish va tinish belgilarini so'z bilan aytish.
 * Tarmoqsiz, Android'siz: oddiy JVM'da sinaladi.
 */
object Dictation {
    class Result(val text: String, val caret: Int)

    private const val NO_SPACE_BEFORE = ",.;:!?)»”%"

    /**
     * [old] matnning [selStart]..[selEnd] oralig'i (kursor yoki tanlangan qism) o'rniga [add] qo'yiladi.
     * So'zlar orasida bo'sh joy kerak bo'lsa qo'shiladi. Kursor qo'yilgan matn oxiriga o'tadi.
     * Tanlov noma'lum (-1) bo'lsa, matn oxiriga qo'shiladi.
     */
    fun merge(old: String, selStart: Int, selEnd: Int, add: String): Result {
        val a = add.trim()
        var s = if (selStart in 0..old.length) selStart else old.length
        var e = if (selEnd in 0..old.length) selEnd else s
        if (e < s) {
            val t = s
            s = e
            e = t
        }
        if (a.isEmpty()) return Result(old, e)
        val before = old.substring(0, s)
        val after = old.substring(e)
        val sb = StringBuilder(before)
        if (before.isNotEmpty() && !before.last().isWhitespace() && NO_SPACE_BEFORE.indexOf(a.first()) < 0) sb.append(' ')
        sb.append(a)
        val caret = sb.length
        if (after.isNotEmpty() && !after.first().isWhitespace() && NO_SPACE_BEFORE.indexOf(after.first()) < 0) sb.append(' ')
        sb.append(after)
        return Result(sb.toString(), caret)
    }

    /** Nutqni aniqlash qaytargan matndagi turli apostroflarni bitta oddiy apostrofga keltiradi (o', g'). */
    fun normalizeApostrophes(s: String): String = s.replace(Regex("[ʻʼ‘’`´′]"), "'")

    private val PUNCT_SINGLE: Map<String, String> = mapOf(
        "nuqta" to ".", "vergul" to ",", "tire" to "-",
    )
    private val PUNCT_DOUBLE: Map<String, String> = mapOf(
        "savol belgisi" to "?", "undov belgisi" to "!", "ikki nuqta" to ":", "nuqtali vergul" to ";",
        "yangi qator" to "\n", "yangi satr" to "\n", "yangi abzats" to "\n\n", "yangi xatboshi" to "\n\n",
        "qavs ochiladi" to "(", "qavs yopiladi" to ")",
    )

    /**
     * «salom vergul qalaysiz savol belgisi» -> «salom, qalaysiz?». Faqat aniq iboralar almashtiriladi.
     * Belgi oldingi so'zga yopishadi; nuqta, undov va savoldan keyingi birinchi harf katta bo'ladi.
     */
    fun punctuate(input: String): String {
        val words = input.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val sb = StringBuilder()
        var capNext = false
        var i = 0
        while (i < words.size) {
            val w = words[i]
            val lw = w.lowercase(Locale.ROOT)
            var sym: String? = null
            var used = 1
            if (i + 1 < words.size) {
                val two = lw + " " + words[i + 1].lowercase(Locale.ROOT)
                val s2 = PUNCT_DOUBLE[two]
                if (s2 != null) {
                    sym = s2
                    used = 2
                }
            }
            if (sym == null) sym = PUNCT_SINGLE[lw]
            if (sym != null) {
                when (sym) {
                    "(" -> {
                        if (sb.isNotEmpty() && !sb.last().isWhitespace()) sb.append(' ')
                        sb.append(sym)
                    }
                    "\n", "\n\n" -> {
                        while (sb.isNotEmpty() && sb.last() == ' ') sb.setLength(sb.length - 1)
                        sb.append(sym)
                        capNext = true
                    }
                    "-" -> sb.append(" - ")
                    else -> {
                        while (sb.isNotEmpty() && sb.last() == ' ') sb.setLength(sb.length - 1)
                        sb.append(sym)
                        if (sym == "." || sym == "?" || sym == "!") capNext = true
                    }
                }
                i += used
                continue
            }
            val needSpace = sb.isNotEmpty() && !sb.last().isWhitespace() && sb.last() != '('
            if (needSpace) sb.append(' ')
            sb.append(if (capNext) w.replaceFirstChar { it.uppercase(Locale.ROOT) } else w)
            capNext = false
            i++
        }
        return sb.toString().replace(Regex(" {2,}"), " ").trim()
    }
}
