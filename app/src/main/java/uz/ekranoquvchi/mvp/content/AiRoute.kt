package uz.ekranoquvchi.mvp.content

/**
 * Sun'iy intellekt (kalit + internet) bilan qurilmadagi (internetsiz) usul orasida tanlov (v45).
 * Tarmoqsiz, Android'siz: oddiy JVM'da sinaladi (tools/content/V45Check.kt).
 *
 * Foydalanuvchi tanlovi [Mode]:
 *  - AUTO (tavsiya): kalit, internet va limit tayyor bo'lsa sun'iy intellekt; aks holda qurilmadagi usul, sababi aytiladi.
 *    Sun'iy intellekt so'rovi o'rtasida muvaffaqiyatsiz bo'lsa (limit tugadi, tarmoq uzildi) ham qurilma usuliga o'tiladi.
 *  - AI_ONLY: faqat sun'iy intellekt. Tayyor bo'lmasa sababi aytiladi, qurilma usuli ishlatilmaydi (avvalgi xatti-harakat).
 *  - DEVICE_ONLY: faqat qurilmada: tarmoqqa hech narsa yuborilmaydi.
 */
object AiRoute {
    enum class Mode(val value: String) {
        AUTO("auto"),
        AI_ONLY("ai"),
        DEVICE_ONLY("device");

        companion object {
            fun of(value: String?): Mode = values().firstOrNull { it.value == value } ?: AUTO
        }
    }

    enum class Way { AI, DEVICE, BLOCKED }

    enum class Reason { NONE, USER_DEVICE, ONLINE_OFF, NO_KEY, NO_NETWORK, LIMIT, KEY_INVALID, CREDIT, SERVER, ERROR, SENSITIVE }

    /**
     * @param limitUntilMs hamma kalit va modellar to'silgan bo'lsa, eng erta tiklanish vaqti (epoch ms); aks holda 0
     */
    class Situation(
        val onlineOn: Boolean,
        val hasKey: Boolean,
        val networkUp: Boolean,
        val limitUntilMs: Long,
        val nowMs: Long,
    )

    class Plan(val way: Way, val reason: Reason, val limitUntilMs: Long = 0L)

    /** So'rov yuborishdan OLDIN: hozirgi vaziyatga qarab yo'nalish. */
    fun plan(mode: Mode, s: Situation): Plan {
        if (mode == Mode.DEVICE_ONLY) return Plan(Way.DEVICE, Reason.USER_DEVICE)
        val problem = problemOf(s)
        if (problem == Reason.NONE) return Plan(Way.AI, Reason.NONE)
        return if (mode == Mode.AUTO) Plan(Way.DEVICE, problem, s.limitUntilMs) else Plan(Way.BLOCKED, problem, s.limitUntilMs)
    }

    /** Sun'iy intellekt so'rovi yuborilgach muvaffaqiyatsiz tugadi: avtomatik rejimda qurilma usuliga o'tiladi. */
    fun afterFailure(mode: Mode, reason: Reason, limitUntilMs: Long = 0L): Plan =
        if (mode == Mode.AUTO) Plan(Way.DEVICE, reason, limitUntilMs) else Plan(Way.BLOCKED, reason, limitUntilMs)

    private fun problemOf(s: Situation): Reason = when {
        !s.onlineOn -> Reason.ONLINE_OFF
        !s.hasKey -> Reason.NO_KEY
        !s.networkUp -> Reason.NO_NETWORK
        s.limitUntilMs > s.nowMs -> Reason.LIMIT
        else -> Reason.NONE
    }

    /**
     * Har bir kalit uchun "qachongacha to'silgan" (0 = ishlatsa bo'ladi) ro'yxatidan: hamma kalit to'silgan bo'lsa eng erta
     * tiklanish vaqti, bittasi bo'lsa ham bo'sh bo'lsa 0.
     */
    fun allBlockedUntil(untilPerKey: List<Long>, now: Long): Long {
        if (untilPerKey.isEmpty()) return 0L
        var min = Long.MAX_VALUE
        for (u in untilPerKey) {
            if (u <= now) return 0L
            if (u < min) min = u
        }
        return min
    }

    /** Sabab matni. [untilText]: limit tiklanadigan vaqt ("14:30"); noma'lum bo'lsa null. */
    fun reasonText(reason: Reason, untilText: String?): String = when (reason) {
        Reason.NONE, Reason.USER_DEVICE -> ""
        Reason.ONLINE_OFF -> "Onlayn rejim o'chiq."
        Reason.NO_KEY -> "Sun'iy intellekt kaliti kiritilmagan."
        Reason.NO_NETWORK -> "Internet yo'q."
        Reason.LIMIT ->
            if (untilText.isNullOrEmpty()) "Kalit limiti tugagan." else "Kalit limiti tugagan, soat $untilText da tiklanadi."
        Reason.KEY_INVALID -> "Kalit qabul qilinmadi."
        Reason.CREDIT -> "Hisobda mablag' yetarli emas."
        Reason.SERVER -> "Xizmat band."
        Reason.ERROR -> "Sun'iy intellekt javob bermadi."
        Reason.SENSITIVE -> "Maxfiy ilova: hech narsa internetga yuborilmaydi."
    }

    /** Qurilma usuliga o'tilganda aytiladigan gap (foydalanuvchi o'zi tanlagan bo'lsa bo'sh). */
    fun fallbackSpeech(reason: Reason, untilText: String?): String {
        val why = reasonText(reason, untilText)
        return if (why.isEmpty()) "" else "$why Qurilmada, internetsiz tasvirlayman."
    }

    /** Faqat sun'iy intellekt tanlangan va u ishlamagan holat uchun. */
    fun blockedSpeech(reason: Reason, untilText: String?): String =
        reasonText(reason, untilText) +
            " Sozlamalarda sun'iy intellekt manbasini «Avtomatik» yoki «Faqat qurilmada» qilsangiz, internetsiz ham ishlaydi."

    /** «Sun'iy intellekt holati» e'loni uchun qisqa matn. */
    fun statusText(mode: Mode, s: Situation, provider: String?, keyCount: Int, untilText: String?): String {
        val p = plan(mode, s)
        val modeName = when (mode) {
            Mode.AUTO -> "avtomatik"
            Mode.AI_ONLY -> "faqat sun'iy intellekt"
            Mode.DEVICE_ONLY -> "faqat qurilmada"
        }
        val head = "Manba tanlovi: $modeName. "
        val keys = if (provider == null || keyCount <= 0) "Kalit yo'q. " else "$provider, $keyCount ta kalit. "
        val now = when (p.way) {
            Way.AI -> "Hozir sun'iy intellekt ishlaydi."
            Way.DEVICE ->
                if (p.reason == Reason.USER_DEVICE) "Hozir hamma narsa qurilmada, internetsiz ishlaydi."
                else reasonText(p.reason, untilText) + " Hozir qurilmadagi usul ishlaydi."
            Way.BLOCKED -> reasonText(p.reason, untilText) + " Hozir sun'iy intellekt ishlamaydi."
        }
        return head + keys + now
    }
}
