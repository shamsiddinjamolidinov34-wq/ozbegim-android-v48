package uz.ekranoquvchi.mvp.content

/**
 * Dori yorlig'idan muhim joylarni ajratadi (v45): yaroqlilik muddati va dozalar. Matn telefondagi OCR'dan keladi.
 * Muhim: bu faqat yordamchi. Doza va qabul qoidasi shifokor yoki dorixona xodimi bilan tasdiqlanishi kerak.
 * Tarmoqsiz, Android'siz: oddiy JVM'da sinaladi.
 */
object MedicineText {
    class Info(val expiryYear: Int, val expiryMonth: Int, val doses: List<String>, val expiryDay: Int = 0) {
        val hasExpiry: Boolean get() = expiryYear > 0
    }

    private val MONTHS = listOf(
        "yanvar", "fevral", "mart", "aprel", "may", "iyun", "iyul", "avgust", "sentabr", "oktabr", "noyabr", "dekabr",
    )

    private val EXPIRY_WORD =
        """(?:exp(?:iry)?\.?(?:\s*date)?|best\s*before|use\s*by|yaroqlilik(?:\s*muddati)?|muddati|srok\s*godnosti|godnost)"""

    // "EXP 05/2027", "Yaroqlilik muddati: 31.05.2027", "EXP: 2027-05"
    private val EXPIRY = Regex(
        EXPIRY_WORD + """\s*[:.\-]?\s*([0-9]{4}\s*[./\-]\s*[0-9]{1,2}\s*[./\-]\s*[0-9]{1,2}|[0-9]{1,2}\s*[./\-]\s*[0-9]{1,2}\s*[./\-]\s*[0-9]{2,4}|[0-9]{1,2}\s*[./\-]\s*[0-9]{2,4}|[0-9]{4}\s*[./\-]\s*[0-9]{1,2})""",
        RegexOption.IGNORE_CASE,
    )

    private val DOSE = Regex(
        """(?<![0-9])([0-9]+(?:[.,][0-9]+)?)\s*(mg|mkg|mcg|µg|μg|ml|g|iu|ie|%)(?![a-zA-Z])""",
        RegexOption.IGNORE_CASE,
    )

    private fun unitWord(u: String): String = when (u.lowercase()) {
        "mg" -> "milligramm"
        "mkg", "mcg", "µg", "μg" -> "mikrogramm"
        "ml" -> "millilitr"
        "g" -> "gramm"
        "iu", "ie" -> "xalqaro birlik"
        "%" -> "foiz"
        else -> u
    }

    private fun year4(y: Int): Int = if (y in 0..99) 2000 + y else y

    fun parse(text: String): Info {
        var year = 0
        var month = 0
        var day = 0
        val m = EXPIRY.find(text)
        if (m != null) {
            val parts = m.groupValues[1].split(Regex("\\s*[./\\-]\\s*")).mapNotNull { it.trim().toIntOrNull() }
            when {
                parts.size == 3 -> {
                    // kun.oy.yil yoki yil-oy-kun
                    if (parts[0] >= 1000) { year = year4(parts[0]); month = parts[1]; day = parts[2] } else { year = year4(parts[2]); month = parts[1]; day = parts[0] }
                    // oy/kun tartibida yozilgan (05/31/2027): ikkinchi son 12 dan katta bo'lsa, u kun
                    if (month > 12 && day in 1..12) { val t = month; month = day; day = t }
                }
                parts.size == 2 -> {
                    if (parts[0] >= 1000) { year = parts[0]; month = parts[1] } else { year = year4(parts[1]); month = parts[0] }
                }
            }
            if (month !in 1..12) month = 0
            if (year !in 2000..2100) { year = 0; month = 0 }
            if (month == 0 || day !in 1..31) day = 0
        }
        val doses = ArrayList<String>()
        for (d in DOSE.findAll(text)) {
            val n = d.groupValues[1].replace(',', '.').let { if (it.endsWith(".0")) it.dropLast(2) else it }
            val w = n + " " + unitWord(d.groupValues[2])
            if (w !in doses) doses.add(w)
            if (doses.size >= 6) break
        }
        return Info(year, month, doses, day)
    }

    /** Yaroqlilik muddati o'tganmi (oy noma'lum bo'lsa, yil tugaguncha o'tgan hisoblanmaydi). */
    fun expired(i: Info, nowYear: Int, nowMonth: Int, nowDay: Int = 0): Boolean {
        if (!i.hasExpiry) return false
        if (i.expiryYear != nowYear) return i.expiryYear < nowYear
        if (i.expiryMonth !in 1..12) return false
        if (i.expiryMonth != nowMonth) return i.expiryMonth < nowMonth
        // To'liq sana (kun.oy.yil) yozilgan bo'lsa, shu oy ichida o'tgan kun ham hisoblanadi
        return i.expiryDay in 1..31 && nowDay > 0 && i.expiryDay < nowDay
    }

    fun expiryText(i: Info): String {
        if (!i.hasExpiry) return ""
        if (i.expiryMonth !in 1..12) return "${i.expiryYear} yil"
        val day = if (i.expiryDay > 0) "${i.expiryDay}-" else ""
        return "${i.expiryYear} yil $day${MONTHS[i.expiryMonth - 1]}"
    }

    /** Aytiladigan xulosa. [text] — yorliqdan o'qilgan yozuv (bo'sh bo'lishi mumkin). */
    fun speech(text: String, nowYear: Int, nowMonth: Int, nowDay: Int = 0): String {
        val clean = text.replace(Regex("\\s+"), " ").trim()
        if (clean.isEmpty()) {
            return "Yorliqdan yozuv o'qilmadi. Yorug'lik yetarli ekanini tekshiring, yorliqni telefonga yaqinroq va tekis tuting, qayta suratga oling."
        }
        val info = parse(clean)
        val sb = StringBuilder("Dori yorlig'i. ")
        if (info.hasExpiry) {
            sb.append("Yaroqlilik muddati: ").append(expiryText(info)).append(". ")
            if (expired(info, nowYear, nowMonth, nowDay)) sb.append("Diqqat: muddati o'tgan bo'lishi mumkin, ichmang, dorixonada so'rang. ")
        } else {
            sb.append("Yaroqlilik muddati topilmadi, o'zingiz tekshiring. ")
        }
        if (info.doses.isNotEmpty()) sb.append("Topilgan miqdorlar: ").append(info.doses.joinToString(", ")).append(". ")
        sb.append("Dozani shifokor yoki dorixona xodimi bilan tasdiqlang. ")
        sb.append("Yorliqdagi yozuv: ").append(clean)
        return sb.toString().trim()
    }
}
