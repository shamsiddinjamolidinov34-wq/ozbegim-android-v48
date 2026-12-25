package uz.ekranoquvchi.mvp.content

import java.util.Locale

/**
 * Ovozli buyruqlar grammatikasi (v45): aytilgan jumlani O'zbegim amali nomiga ([GestureAction] nomi) aylantiradi.
 * Tarmoqsiz, Android'siz: oddiy JVM'da sinaladi. Natija — amal nomi (masalan "BACK") yoki null.
 * Eng uzun mos kelgan ibora yutadi ("eslatma qo'sh" "soat" dan ustun). Aytilishdagi kichik xatolar (bir harf) kechiriladi.
 */
object VoiceGrammar {
    private class Entry(val action: String, val phrases: List<String>)

    private val ENTRIES: List<Entry> = listOf(
        Entry("BACK", listOf("orqaga", "ortga", "orqaga qayt", "orqaga o't", "qaytish")),
        Entry("HOME", listOf("bosh ekran", "bosh ekranga o't", "bosh sahifa", "uyga")),
        Entry("RECENTS", listOf("so'nggi ilovalar", "oxirgi ilovalar", "ilovalar ro'yxati")),
        Entry("NOTIFICATIONS", listOf("bildirishnomalar", "bildirishnomalarni och", "xabarnomalar")),
        Entry("QUICK_SETTINGS", listOf("tezkor sozlamalar")),
        Entry("STATUS", listOf("soat necha", "soat nechchi", "soat necha bo'ldi", "vaqt", "soat", "batareya", "zaryad")),
        Entry("DESCRIBE_SCREEN", listOf("ekranni tasvirla", "ekranni tasvirlab ber", "ekranda nima bor", "ekran tavsifi")),
        Entry("DESCRIBE_IMAGE", listOf("rasmni tasvirla", "rasmga tavsif", "rasm tavsifi")),
        Entry("READ_IMAGE_TEXT", listOf("rasmdagi yozuvni o'qi", "rasmdagi yozuv", "yozuvni o'qi")),
        Entry("CAMERA_READ", listOf("kamera", "kamerani och", "atrofni tasvirla", "atrofga qara", "suratga ol")),
        Entry("WHERE_AM_I", listOf("men qayerdaman", "qayerdaman", "joylashuvim", "manzilim", "joylashuv")),
        Entry("SOS", listOf("sos", "sos yubor", "yordam kerak", "yordam chaqir", "tez yordam chaqir")),
        Entry("ADD_REMINDER", listOf("eslatma qo'sh", "eslatma qo'y", "yangi eslatma", "eslat")),
        Entry("SHOW_REMINDERS", listOf("eslatmalar", "eslatmalarim", "eslatmalarni och")),
        Entry("DICTATE", listOf("yozib ber", "ovozli yozish", "diktovka", "yoz")),
        Entry("REPEAT_LAST", listOf("takrorla", "takrorlash", "yana ayt", "qayta ayt")),
        Entry("STOP_SPEECH", listOf("to'xtat", "to'xta", "jim", "jim bo'l", "yetarli")),
        Entry("SPEED_UP", listOf("tezroq", "tezlashtir", "tezroq gapir")),
        Entry("SPEED_DOWN", listOf("sekinroq", "sekinlashtir", "sekinroq gapir")),
        Entry("NEXT_ITEM", listOf("keyingi", "keyingisi", "oldinga")),
        Entry("PREV_ITEM", listOf("oldingi", "oldingisi")),
        Entry("ACTIVATE", listOf("bos", "bosish", "faollashtir")),
        Entry("CURTAIN", listOf("ekran pardasi", "pardani yop", "parda")),
        Entry("OPEN_SETTINGS", listOf("sozlamalar", "sozlamalarni och")),
        Entry("GLOBAL_MENU", listOf("menyu", "menyuni och")),
        Entry("TRANSLATE", listOf("tarjima qil", "tarjima")),
        Entry("AI_STATUS", listOf("sun'iy intellekt holati", "ai holati", "kalit holati", "kalit holatini ayt")),
        Entry("RESCUE", listOf("ovozni tikla", "ovoz va ekranni tikla")),
        Entry("COPY_CODE", listOf("kodni nusxala", "sms kodni nusxala")),
        Entry("LIGHT_LEVEL", listOf("yorug'lik darajasi", "yorug'likni ayt", "yorug'lik")),
        Entry("HELPER_CALL", listOf("yordamchiga qo'ng'iroq", "ko'ruvchiga qo'ng'iroq", "yordamchi")),
    )

    /** Kichik harf, bitta turdagi apostrof, belgilarsiz. */
    fun normalize(text: String): List<String> {
        val s = text.lowercase(Locale.ROOT).replace(Regex("[ʻʼ‘’`´′]"), "'")
        val out = ArrayList<String>()
        for (raw in s.split(Regex("[^\\p{L}\\p{N}']+"))) {
            val w = raw.trim('\'')
            if (w.isNotEmpty()) out.add(w)
        }
        return out
    }

    private fun lev(a: String, b: String): Int {
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (j in 0..b.length) d[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
            }
        }
        return d[a.length][b.length]
    }

    private fun same(a: String, b: String): Boolean = a == b || (a.length >= 6 && b.length >= 6 && lev(a, b) <= 1)

    private fun contains(words: List<String>, phrase: List<String>): Boolean {
        if (phrase.isEmpty() || phrase.size > words.size) return false
        for (start in 0..words.size - phrase.size) {
            var ok = true
            for (k in phrase.indices) {
                if (!same(words[start + k], phrase[k])) {
                    ok = false
                    break
                }
            }
            if (ok) return true
        }
        return false
    }

    /** Eng yaxshi mos kelgan amal nomi yoki null. */
    fun match(text: String): String? {
        val words = normalize(text)
        if (words.isEmpty()) return null
        var best: String? = null
        var bestScore = 0
        for (e in ENTRIES) {
            for (p in e.phrases) {
                val ph = normalize(p)
                if (!contains(words, ph)) continue
                // Butun jumla aynan shu iborami: ustunlik
                val score = ph.size * 2 + if (ph.size == words.size) 1 else 0
                if (score > bestScore) {
                    bestScore = score
                    best = e.action
                }
            }
        }
        return best
    }

    /** Buyruqlar ro'yxati (yordam uchun): har bir amalning birinchi iborasi. */
    fun examples(): List<String> = ENTRIES.map { it.phrases.first() }
}
