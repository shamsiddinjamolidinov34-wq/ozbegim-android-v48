package uz.ekranoquvchi.mvp.content

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Ovozli eslatma matnini tushunadi (v45): «ertaga soat 9 da dori ichish», «indinga kechqurun soat sakkizda», «5 daqiqadan keyin
 * choy qo'yish», «har kuni soat 8 da dori ichish», «dushanba kuni soat 10 da».
 * Tarmoqsiz, Android'siz: oddiy JVM'da sinaladi. Faqat lotin yozuvi (nutqni aniqlash o'zbekchani lotinda qaytaradi).
 * Aytilishlar taxminiy: lingvist va foydalanuvchilar bilan sinab, kerak bo'lsa kengaytiriladi.
 */
object UzReminder {
    const val REPEAT_NONE = 0
    const val REPEAT_DAILY = 1
    const val REPEAT_WEEKLY = 2

    /** [whenText]: tasdiq uchun, masalan "ertaga soat 9:00 da" yoki "5 daqiqadan keyin". */
    class Parsed(val atMs: Long, val repeat: Int, val text: String, val medicine: Boolean, val whenText: String)

    private enum class Part { NONE, MORNING, NOON, AFTERNOON, EVENING, NIGHT }

    private val UNITS = mapOf(
        "bir" to 1, "ikki" to 2, "uch" to 3, "to'rt" to 4, "besh" to 5, "olti" to 6, "yetti" to 7, "sakkiz" to 8, "to'qqiz" to 9,
    )
    private val TENS = mapOf("o'n" to 10, "yigirma" to 20, "o'ttiz" to 30, "qirq" to 40, "ellik" to 50, "oltmish" to 60)
    private val WEEKDAYS = mapOf(
        "dushanba" to Calendar.MONDAY, "seshanba" to Calendar.TUESDAY, "chorshanba" to Calendar.WEDNESDAY,
        "payshanba" to Calendar.THURSDAY, "juma" to Calendar.FRIDAY, "shanba" to Calendar.SATURDAY,
        "yakshanba" to Calendar.SUNDAY,
    )

    /** Calendar.DAY_OF_WEEK (1 = yakshanba) bo'yicha hafta kuni nomi. */
    private val WEEKDAY_NAMES = arrayOf("", "yakshanba", "dushanba", "seshanba", "chorshanba", "payshanba", "juma", "shanba")

    private val MEDICINE = Regex("dori|tabletka|ukol|inyeksiya|vitamin|sirop|tomchi|insulin|kapsula")
    private val HHMM = Regex("^([0-9]{1,2})[:.]([0-9]{2})$")
    private val LEAD_FILLERS = setOf("eslatma", "eslat", "eslatib", "eslating", "menga", "iltimos")
    private val TAIL_FILLERS = setOf("eslat", "eslatib", "eslating", "qo'y", "qo'ying", "qo'yib", "deb", "iltimos")

    private fun tokenize(input: String): List<String> {
        val s = input.lowercase(Locale.ROOT).replace(Regex("[ʻʼ‘’`´′]"), "'")
        val out = ArrayList<String>()
        for (raw in s.split(Regex("\\s+"))) {
            val t = raw.trim { it == ',' || it == ';' || it == '!' || it == '?' || it == '"' || it == '«' || it == '»' || it == '.' || it == '(' || it == ')' }
            if (t.isNotEmpty()) out.add(t)
        }
        return out
    }

    /** "sakkizda", "beshga", "o'ndan" kabi qo'shimchali son so'zlaridan qo'shimchani olib tashlaydi. */
    private fun stripSuffix(w: String): String {
        for (s in arrayOf("dan", "da", "ga")) {
            if (w.length > s.length + 1 && w.endsWith(s)) return w.substring(0, w.length - s.length)
        }
        return w
    }

    private fun unitOf(w: String): Int? = UNITS[w] ?: UNITS[stripSuffix(w)]

    private fun tensOf(w: String): Int? = TENS[w] ?: TENS[stripSuffix(w)]

    /** i dan boshlab son o'qiydi (raqam yoki so'z): (qiymat, sarflangan token soni) yoki null. */
    private fun number(t: List<String>, i: Int): Pair<Int, Int>? {
        if (i >= t.size) return null
        val w = t[i]
        if (w.isNotEmpty() && w.length <= 3 && w.all { it in '0'..'9' }) return Pair(w.toInt(), 1)
        if (w == "nol") return Pair(0, 1)
        val tens = tensOf(w)
        if (tens != null) {
            val u = if (i + 1 < t.size) unitOf(t[i + 1]) else null
            return if (u != null) Pair(tens + u, 2) else Pair(tens, 1)
        }
        val u = unitOf(w)
        return if (u != null) Pair(u, 1) else null
    }

    private fun isAfter(w: String): Boolean = w == "keyin" || w == "so'ng" || w == "song" || w == "keyinroq" || w == "o'tgach"

    private fun weekdayOf(w: String): Int? {
        for ((name, day) in WEEKDAYS) if (w.startsWith(name)) return day
        return null
    }

    /** Matnni tahlil qiladi; vaqt aniqlanmasa yoki vaqt o'tib ketgan bo'lsa null. */
    fun parse(input: String, nowMs: Long, tz: TimeZone = TimeZone.getDefault()): Parsed? {
        val t = tokenize(input)
        if (t.isEmpty()) return null
        val used = BooleanArray(t.size)
        var repeat = REPEAT_NONE

        // Takrorlanish: "har kuni", "har hafta", "har dushanba kuni"
        var weekday: Int? = null
        for (i in 0 until t.size - 1) {
            if (t[i] != "har") continue
            val nx = t[i + 1]
            val wd = weekdayOf(nx)
            if (nx == "kuni" || nx == "kun" || nx == "kunda") {
                repeat = REPEAT_DAILY
                used[i] = true
                used[i + 1] = true
            } else if (nx == "hafta" || nx == "haftada") {
                repeat = REPEAT_WEEKLY
                used[i] = true
                used[i + 1] = true
            } else if (wd != null) {
                repeat = REPEAT_WEEKLY
                weekday = wd
                used[i] = true
                used[i + 1] = true
                if (i + 2 < t.size && (t[i + 2] == "kuni" || t[i + 2] == "kun")) used[i + 2] = true
            }
        }

        // Nisbiy vaqt: "5 daqiqadan keyin", "ikki soatdan keyin", "yarim soatdan keyin", "3 kundan keyin"
        var relMs = -1L
        var relText = ""
        for (i in t.indices) {
            if (used[i]) continue
            if (t[i] == "yarim" && i + 2 < t.size && t[i + 1].startsWith("soat") && isAfter(t[i + 2])) {
                relMs = 30L * 60_000L
                relText = "yarim soatdan keyin"
                used[i] = true
                used[i + 1] = true
                used[i + 2] = true
                break
            }
            val n = number(t, i) ?: continue
            val j = i + n.second
            if (j + 1 >= t.size || !isAfter(t[j + 1])) continue
            val unit = t[j]
            val (mult, word) = when {
                unit.startsWith("daqiqa") || unit.startsWith("minut") -> Pair(60_000L, "daqiqadan")
                unit.startsWith("soat") -> Pair(3_600_000L, "soatdan")
                unit.startsWith("kun") -> Pair(86_400_000L, "kundan")
                else -> continue
            }
            if (n.first <= 0) continue
            relMs = n.first * mult
            relText = "${n.first} $word keyin"
            for (k in i..j + 1) used[k] = true
            break
        }
        if (relMs > 0L) {
            return finish(t, used, nowMs + relMs, REPEAT_NONE, relText)
        }

        // Kun: bugun, ertaga, indinga, hafta kuni
        var dayOffset = -1
        for (i in t.indices) {
            if (used[i]) continue
            when (t[i]) {
                "bugun" -> { dayOffset = 0; used[i] = true }
                "ertaga", "ertangi" -> { dayOffset = 1; used[i] = true }
                "indinga", "indin" -> { dayOffset = 2; used[i] = true }
                else -> {
                    val wd = weekdayOf(t[i])
                    if (wd != null && weekday == null) {
                        weekday = wd
                        used[i] = true
                        if (i + 1 < t.size && (t[i + 1] == "kuni" || t[i + 1] == "kun")) used[i + 1] = true
                    }
                }
            }
        }

        // Kun qismi: ertalab, tushda, tushdan keyin, kechqurun, kechasi
        var part = Part.NONE
        for (i in t.indices) {
            if (used[i]) continue
            val w = t[i]
            val p = when {
                w.startsWith("ertalab") || w.startsWith("tongda") -> Part.MORNING
                w.startsWith("tushdan") && i + 1 < t.size && isAfter(t[i + 1]) -> Part.AFTERNOON
                w.startsWith("tushda") || w.startsWith("peshin") || w.startsWith("tushlik") -> Part.NOON
                w.startsWith("kechqurun") || w.startsWith("oqshom") -> Part.EVENING
                w.startsWith("kechasi") || w.startsWith("tunda") -> Part.NIGHT
                w.startsWith("kunduzi") -> Part.AFTERNOON
                else -> null
            }
            if (p != null) {
                part = p
                used[i] = true
                if (p == Part.AFTERNOON && w.startsWith("tushdan")) used[i + 1] = true
                break
            }
        }

        // Soat: "soat 9 da", "soat to'qqiz yarimda", "9:30", "9 da", "soat 9 dan 15 daqiqa" emas
        var hour = -1
        var minute = 0
        for (i in t.indices) {
            if (used[i]) continue
            val m = HHMM.find(t[i])
            if (m != null) {
                hour = m.groupValues[1].toInt()
                minute = m.groupValues[2].toInt()
                used[i] = true
                if (i > 0 && t[i - 1] == "soat") used[i - 1] = true
                if (i + 1 < t.size && (t[i + 1] == "da" || t[i + 1] == "ga")) used[i + 1] = true
                break
            }
        }
        if (hour < 0) {
            for (i in t.indices) {
                if (used[i] || t[i] != "soat") continue
                val n = number(t, i + 1) ?: continue
                hour = n.first
                used[i] = true
                var k = i + 1
                for (c in 0 until n.second) used[k++] = true
                if (k < t.size && !used[k] && t[k].startsWith("yarim")) {
                    minute = 30
                    used[k] = true
                    k++
                } else if (k + 1 < t.size && !used[k] && !used[k + 1]) {
                    val mm = number(t, k)
                    if (mm != null && k + mm.second < t.size && t[k + mm.second].startsWith("daqiqa")) {
                        minute = mm.first
                        for (c in 0 until mm.second + 1) used[k + c] = true
                        k += mm.second + 1
                    }
                }
                if (k < t.size && !used[k] && (t[k] == "da" || t[k] == "ga" || t[k] == "larda")) used[k] = true
                break
            }
        }
        if (hour < 0) {
            for (i in t.indices) {
                if (used[i]) continue
                val n = number(t, i) ?: continue
                val k = i + n.second
                if (k < t.size && (t[k] == "da" || t[k] == "ga")) {
                    hour = n.first
                    for (c in i..k) used[c] = true
                    break
                }
                if (k < t.size && t[k].startsWith("yarim")) {
                    hour = n.first
                    minute = 30
                    for (c in i..k) used[c] = true
                    break
                }
            }
        }
        if (hour > 23 || minute > 59) return null

        val hasClock = hour >= 0
        val hasDay = dayOffset >= 0 || weekday != null
        if (!hasClock && part == Part.NONE && !hasDay && repeat == REPEAT_NONE) return null
        if (!hasClock && !hasDay && part == Part.NONE) {
            // faqat "har kuni ..." (soatsiz): vaqt aniq emas
            return null
        }

        var h = hour
        var min = minute
        if (!hasClock) {
            h = when (part) {
                Part.MORNING -> 8
                Part.NOON -> 13
                Part.AFTERNOON -> 15
                Part.EVENING -> 19
                Part.NIGHT -> 22
                Part.NONE -> 9
            }
            min = 0
        } else {
            when (part) {
                Part.AFTERNOON, Part.EVENING -> if (h in 1..11) h += 12
                Part.NIGHT -> if (h in 6..11) h += 12 else if (h == 12) h = 0
                Part.NOON -> if (h in 1..5) h += 12
                else -> Unit
            }
        }

        val atMs = resolve(nowMs, tz, dayOffset, weekday, h, min, hasClock && part == Part.NONE && !hasDay && hour in 1..12 && repeat == REPEAT_NONE, repeat)
            ?: return null
        val whenText = whenText(atMs, nowMs, tz, repeat, h, min)
        return finish(t, used, atMs, repeat, whenText)
    }

    private fun finish(t: List<String>, used: BooleanArray, atMs: Long, repeat: Int, whenText: String): Parsed {
        val rest = ArrayList<String>()
        for (i in t.indices) if (!used[i]) rest.add(t[i])
        while (rest.isNotEmpty() && rest.first() in LEAD_FILLERS) rest.removeAt(0)
        while (rest.isNotEmpty() && rest.last() in TAIL_FILLERS) rest.removeAt(rest.size - 1)
        var text = rest.joinToString(" ").trim()
        if (text.isEmpty()) text = "Eslatma"
        val medicine = MEDICINE.containsMatchIn(text)
        text = text.substring(0, 1).uppercase(Locale.ROOT) + text.substring(1)
        return Parsed(atMs, repeat, text, medicine, whenText)
    }

    private fun startOfDay(ms: Long, tz: TimeZone): Calendar {
        val c = Calendar.getInstance(tz)
        c.timeInMillis = ms
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c
    }

    private fun at(day: Calendar, addDays: Int, h: Int, m: Int): Long {
        val c = day.clone() as Calendar
        c.add(Calendar.DAY_OF_YEAR, addDays)
        c.set(Calendar.HOUR_OF_DAY, h)
        c.set(Calendar.MINUTE, m)
        return c.timeInMillis
    }

    /**
     * Aniq vaqtni hisoblaydi. [ambiguous12]: kun ham, kun qismi ham aytilmagan va soat 1..12: "soat 9 da" soat keyingi
     * marta 9 ni ko'rsatganda (bugun ertalab, bugun kechqurun yoki ertaga ertalab).
     */
    private fun resolve(nowMs: Long, tz: TimeZone, dayOffset: Int, weekday: Int?, h: Int, m: Int, ambiguous12: Boolean, repeat: Int): Long? {
        val today = startOfDay(nowMs, tz)
        val minFuture = nowMs + 1000L
        if (weekday != null) {
            val cur = today.get(Calendar.DAY_OF_WEEK)
            var delta = (weekday - cur + 7) % 7
            var cand = at(today, delta, h, m)
            if (cand <= minFuture) {
                delta += 7
                cand = at(today, delta, h, m)
            }
            return cand
        }
        if (dayOffset >= 0) {
            val cand = at(today, dayOffset, h, m)
            if (cand > minFuture) return cand
            // "bugun" va vaqt o'tgan: o'tmishga eslatma qo'yib bo'lmaydi. Takroriy bo'lsa, ertangi kunga.
            return if (dayOffset == 0 && repeat != REPEAT_NONE) at(today, 1, h, m) else null
        }
        if (ambiguous12) {
            val am = if (h == 12) 12 else h
            val cands = ArrayList<Long>()
            cands.add(at(today, 0, am, m))
            if (h < 12) cands.add(at(today, 0, h + 12, m))
            cands.add(at(today, 1, am, m))
            cands.sort()
            return cands.firstOrNull { it > minFuture }
        }
        val todayAt = at(today, 0, h, m)
        return if (todayAt > minFuture) todayAt else at(today, 1, h, m)
    }

    /** Eslatma vaqtini so'z bilan: "ertaga soat 9:00 da", "har kuni soat 8:00 da". */
    fun whenText(atMs: Long, nowMs: Long, tz: TimeZone, repeat: Int, h: Int, m: Int): String {
        val clock = String.format(Locale.US, "soat %d:%02d da", h, m)
        val c = Calendar.getInstance(tz)
        c.timeInMillis = atMs
        if (repeat == REPEAT_DAILY) return "har kuni $clock"
        if (repeat == REPEAT_WEEKLY) return "har " + WEEKDAY_NAMES[c.get(Calendar.DAY_OF_WEEK)] + " kuni $clock"
        return dayLabel(atMs, nowMs, tz) + " " + clock
    }

    /** Ro'yxat va tasdiq uchun: atMs dan soat va daqiqa olinadi. */
    fun describe(atMs: Long, nowMs: Long, tz: TimeZone, repeat: Int): String {
        val c = Calendar.getInstance(tz)
        c.timeInMillis = atMs
        return whenText(atMs, nowMs, tz, repeat, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
    }

    private fun dayLabel(atMs: Long, nowMs: Long, tz: TimeZone): String {
        val a = startOfDay(atMs, tz)
        val n = startOfDay(nowMs, tz)
        val days = Math.round((a.timeInMillis - n.timeInMillis) / 86_400_000.0).toInt()
        return when {
            days == 0 -> "bugun"
            days == 1 -> "ertaga"
            days == 2 -> "indinga"
            days in 3..6 -> WEEKDAY_NAMES[a.get(Calendar.DAY_OF_WEEK)] + " kuni"
            else -> String.format(Locale.US, "%02d.%02d.%d", a.get(Calendar.DAY_OF_MONTH), a.get(Calendar.MONTH) + 1, a.get(Calendar.YEAR))
        }
    }

    /** Keyingi takroriy vaqt (takroriy eslatma ishga tushgach): kun yoki hafta qo'shiladi, hozirdan keyin bo'lguncha. */
    fun nextRepeat(atMs: Long, repeat: Int, nowMs: Long, tz: TimeZone): Long {
        if (repeat == REPEAT_NONE) return 0L
        val c = Calendar.getInstance(tz)
        c.timeInMillis = atMs
        val step = if (repeat == REPEAT_DAILY) 1 else 7
        var guard = 0
        while (c.timeInMillis <= nowMs + 1000L && guard < 800) {
            c.add(Calendar.DAY_OF_YEAR, step)
            guard++
        }
        return c.timeInMillis
    }
}
