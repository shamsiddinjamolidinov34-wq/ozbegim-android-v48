package uz.ekranoquvchi.mvp.content

/**
 * Hisoblagich (elektr, suv, gaz) ko'rsatkichini OCR matnidan ajratadi (v45). Raqamlar bittalab o'qiladi, chunki
 * hisoblagichda "012345" sonni emas, ko'rsatkichni bildiradi. Tarmoqsiz, Android'siz: oddiy JVM'da sinaladi.
 */
object MeterText {
    private val DIGIT_WORDS = arrayOf("nol", "bir", "ikki", "uch", "to'rt", "besh", "olti", "yetti", "sakkiz", "to'qqiz")
    private val NUM = Regex("""[0-9]+(?:[.,][0-9]+)?""")

    /** "0 1 2 3 4" kabi bittalab ajralgan raqamlar ("01234" ga birlashtiriladi): ML Kit ba'zan hisoblagichni shunday o'qiydi. */
    private val SPACED = Regex("""(?<![0-9.,])[0-9](?: [0-9])+(?![0-9])""")

    /** Topilgan sonlar: raqami ko'p bo'lgani birinchi (hisoblagich ko'rsatkichi odatda eng uzun son). */
    fun find(text: String): List<String> {
        val merged = SPACED.replace(text.replace(Regex("[ \\t]+"), " ")) { it.value.replace(" ", "") }
        val all = NUM.findAll(merged).map { it.value }.toList()
        return all.distinct().sortedByDescending { n -> n.count { it in '0'..'9' } }.take(4)
    }

    /** "012,5" -> "nol bir ikki, vergul, besh": uchtadan guruhlab, bittalab. */
    fun spoken(number: String): String {
        val sep = number.indexOfFirst { it == '.' || it == ',' }
        val whole = if (sep >= 0) number.substring(0, sep) else number
        val frac = if (sep >= 0) number.substring(sep + 1) else ""
        fun digits(s: String): String {
            val words = s.filter { it in '0'..'9' }.map { DIGIT_WORDS[it - '0'] }
            return words.chunked(3).joinToString(", ") { it.joinToString(" ") }
        }
        val w = digits(whole)
        return if (frac.isEmpty()) w else "$w, vergul, ${digits(frac)}"
    }

    fun summary(text: String): String {
        val found = find(text)
        if (found.isEmpty()) {
            return "Raqam topilmadi. Hisoblagichni yorug'da, telefonga yaqinroq va tekis tutib qayta suratga oling."
        }
        val sb = StringBuilder("Hisoblagich ko'rsatkichi: ").append(spoken(found[0])).append(". ")
        if (found.size > 1) sb.append("Boshqa raqamlar: ").append(found.drop(1).joinToString("; ") { spoken(it) }).append(". ")
        sb.append("Avtomatik o'qish xato qilishi mumkin: muhim bo'lsa, ko'rsatkichni qayta tekshiring.")
        return sb.toString()
    }
}
