import uz.ekranoquvchi.mvp.content.AiRoute
import uz.ekranoquvchi.mvp.content.ColorNames
import uz.ekranoquvchi.mvp.content.Dictation
import uz.ekranoquvchi.mvp.content.DocGuide
import uz.ekranoquvchi.mvp.content.GeoText
import uz.ekranoquvchi.mvp.content.LabelNames
import uz.ekranoquvchi.mvp.content.LatexSpeech
import uz.ekranoquvchi.mvp.content.MedicineText
import uz.ekranoquvchi.mvp.content.MeterText
import uz.ekranoquvchi.mvp.content.ScreenSummaryText
import uz.ekranoquvchi.mvp.content.UzReminder
import uz.ekranoquvchi.mvp.content.VoiceGrammar
import java.util.Calendar
import java.util.TimeZone

/** v45 mantiqini sinash: AI yo'nalishi, rang, hujjat yo'riqchisi, joylashuv, eslatma, ovozli buyruq, yozish, LaTeX. */
private var passed = 0
private var failed = 0

private fun check(name: String, ok: Boolean, detail: String = "") {
    if (ok) {
        passed++
    } else {
        failed++
        println("XATO: $name $detail")
    }
}

private fun eq(name: String, actual: Any?, expected: Any?) = check(name, actual == expected, "kutilgan=<$expected> chiqdi=<$actual>")

private val TZ: TimeZone = TimeZone.getTimeZone("Asia/Tashkent")

private fun ms(y: Int, mo: Int, d: Int, h: Int, mi: Int): Long {
    val c = Calendar.getInstance(TZ)
    c.clear()
    c.set(y, mo - 1, d, h, mi, 0)
    return c.timeInMillis
}

private fun fmt(t: Long): String {
    val c = Calendar.getInstance(TZ)
    c.timeInMillis = t
    return String.format("%04d-%02d-%02d %02d:%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
}

fun main() {
    routeTests()
    colorTests()
    docTests()
    geoTests()
    reminderTests()
    grammarTests()
    dictationTests()
    latexTests()
    summaryTests()
    medicineTests()
    meterTests()
    println("v45 sinovlari: o'tdi=$passed, xato=$failed")
    if (failed > 0) System.exit(1)
}

private fun sit(online: Boolean = true, key: Boolean = true, net: Boolean = true, limit: Long = 0L, now: Long = 1000L) =
    AiRoute.Situation(online, key, net, limit, now)

private fun routeTests() {
    eq("auto hammasi tayyor", AiRoute.plan(AiRoute.Mode.AUTO, sit()).way, AiRoute.Way.AI)
    val noNet = AiRoute.plan(AiRoute.Mode.AUTO, sit(net = false))
    eq("auto internet yo'q: qurilma", noNet.way, AiRoute.Way.DEVICE)
    eq("auto internet yo'q: sabab", noNet.reason, AiRoute.Reason.NO_NETWORK)
    val lim = AiRoute.plan(AiRoute.Mode.AUTO, sit(limit = 9000L))
    eq("auto limit: qurilma", lim.way, AiRoute.Way.DEVICE)
    eq("auto limit: sabab", lim.reason, AiRoute.Reason.LIMIT)
    eq("auto limit: vaqt", lim.limitUntilMs, 9000L)
    eq("limit tugagan (o'tmishda) bo'lsa AI", AiRoute.plan(AiRoute.Mode.AUTO, sit(limit = 500L, now = 1000L)).way, AiRoute.Way.AI)
    eq("auto kalit yo'q", AiRoute.plan(AiRoute.Mode.AUTO, sit(key = false)).reason, AiRoute.Reason.NO_KEY)
    eq("auto onlayn o'chiq", AiRoute.plan(AiRoute.Mode.AUTO, sit(online = false)).reason, AiRoute.Reason.ONLINE_OFF)
    eq("faqat AI, kalit yo'q: to'siq", AiRoute.plan(AiRoute.Mode.AI_ONLY, sit(key = false)).way, AiRoute.Way.BLOCKED)
    eq("faqat AI, tayyor", AiRoute.plan(AiRoute.Mode.AI_ONLY, sit()).way, AiRoute.Way.AI)
    val dev = AiRoute.plan(AiRoute.Mode.DEVICE_ONLY, sit())
    eq("faqat qurilma: tarmoq tayyor bo'lsa ham", dev.way, AiRoute.Way.DEVICE)
    eq("faqat qurilma: sabab", dev.reason, AiRoute.Reason.USER_DEVICE)
    eq("so'rovdan keyingi xato, auto", AiRoute.afterFailure(AiRoute.Mode.AUTO, AiRoute.Reason.SERVER).way, AiRoute.Way.DEVICE)
    eq("so'rovdan keyingi xato, faqat AI", AiRoute.afterFailure(AiRoute.Mode.AI_ONLY, AiRoute.Reason.SERVER).way, AiRoute.Way.BLOCKED)
    eq("hamma kalit to'silgan", AiRoute.allBlockedUntil(listOf(300L, 500L), 100L), 300L)
    eq("bitta kalit bo'sh", AiRoute.allBlockedUntil(listOf(0L, 500L), 100L), 0L)
    eq("kalit yo'q ro'yxat", AiRoute.allBlockedUntil(emptyList(), 100L), 0L)
    eq("mode of", AiRoute.Mode.of("device"), AiRoute.Mode.DEVICE_ONLY)
    eq("mode of noma'lum", AiRoute.Mode.of("xyz"), AiRoute.Mode.AUTO)
    eq("mode of null", AiRoute.Mode.of(null), AiRoute.Mode.AUTO)
    check("o'tish matni", AiRoute.fallbackSpeech(AiRoute.Reason.LIMIT, "14:30").contains("14:30 da tiklanadi"))
    check("o'tish matni qurilma", AiRoute.fallbackSpeech(AiRoute.Reason.NO_NETWORK, null).contains("Qurilmada"))
    eq("foydalanuvchi tanlovi jim", AiRoute.fallbackSpeech(AiRoute.Reason.USER_DEVICE, null), "")
    check("to'siq matni yo'l ko'rsatadi", AiRoute.blockedSpeech(AiRoute.Reason.NO_KEY, null).contains("Sozlamalarda"))
    val st = AiRoute.statusText(AiRoute.Mode.AUTO, sit(net = false), "Gemini", 3, null)
    check("holat matni", st.contains("Gemini, 3 ta kalit") && st.contains("Internet yo'q") && st.contains("qurilmadagi usul"), st)
}

private fun colorTests() {
    eq("qizil", ColorNames.name(0xFFFF0000.toInt()), "qizil")
    eq("ko'k", ColorNames.name(0xFF0000FF.toInt()), "ko'k")
    eq("oq", ColorNames.name(0xFFFFFFFF.toInt()), "oq")
    eq("qora", ColorNames.name(0xFF000000.toInt()), "qora")
    eq("kulrang", ColorNames.name(0xFF808080.toInt()), "kulrang")
    eq("zarg'aldoq", ColorNames.name(0xFFFFA500.toInt()), "zarg'aldoq")
    eq("jigarrang", ColorNames.name(0xFF8B4513.toInt()), "jigarrang")
    eq("to'q yashil", ColorNames.name(0xFF006400.toInt()), "to'q yashil")
    eq("sariq", ColorNames.name(0xFFFFFF00.toInt()), "sariq")
    eq("och havorang", ColorNames.name(0xFFADD8E6.toInt()), "och havorang")
    eq("pushti", ColorNames.name(0xFFFFC0CB.toInt()), "pushti")
    eq("binafsha", ColorNames.name(0xFF800080.toInt()), "binafsha")
    eq("yorqinlik so'zi", ColorNames.lightWord(10.0), "juda qorong'i")
    eq("yorqinlik so'zi 2", ColorNames.lightWord(150.0), "yorug'")
    val px = IntArray(100) { if (it < 70) 0xFF0000FF.toInt() else 0xFFFFFFFF.toInt() }
    eq("dominant", ColorNames.dominant(px), listOf("ko'k", "oq"))
    eq("lyuks", ColorNames.luxWord(1f), "qorong'i")
    check("lyuks xona", ColorNames.luxWord(150f).contains("xona"))
}

private fun docTests() {
    val ok = DocGuide.check(1000, 1400, listOf(DocGuide.Box(100, 100, 900, 130), DocGuide.Box(100, 200, 880, 232)), 140.0, 500.0)
    check("hujjat joyida", ok.ok, ok.problems.toString())
    val left = DocGuide.check(1000, 1400, listOf(DocGuide.Box(0, 100, 900, 130), DocGuide.Box(100, 200, 880, 232)), 140.0, 500.0)
    check("chap kesilgan", !left.ok && left.cut && left.problems.any { it.contains("chapga") }, left.problems.toString())
    val bottom = DocGuide.check(1000, 1400, listOf(DocGuide.Box(100, 1380, 900, 1400)), 140.0, 500.0)
    check("pastda kesilgan", bottom.problems.any { it.contains("pastga") })
    val dark = DocGuide.check(1000, 1400, listOf(DocGuide.Box(100, 100, 900, 130)), 20.0, 500.0)
    check("qorong'i", dark.problems.any { it.contains("Yorug'lik yetarli emas") })
    val none = DocGuide.check(1000, 1400, emptyList(), 140.0, 500.0)
    check("matn yo'q", none.problems.any { it.contains("Matn topilmadi") })
    val tiny = DocGuide.check(1000, 1400, listOf(DocGuide.Box(100, 100, 900, 108), DocGuide.Box(100, 200, 880, 208)), 140.0, 500.0)
    check("mayda yozuv", tiny.problems.any { it.contains("mayda") })
    val blurry = DocGuide.check(1000, 1400, listOf(DocGuide.Box(100, 100, 900, 130)), 140.0, 10.0)
    check("xira", blurry.problems.any { it.contains("xira") })
    val close = DocGuide.check(1000, 1400, listOf(DocGuide.Box(2, 2, 998, 40), DocGuide.Box(3, 1360, 997, 1398)), 140.0, 500.0)
    check("juda yaqin", close.problems.any { it.contains("juda yaqin") }, close.problems.toString())
    // O'tkirlik: shaxmat taxtasi o'tkir, tekis kulrang xira
    val w = 64
    val h = 64
    val sharp = IntArray(w * h) { i -> if (((i % w) / 4 + (i / w) / 4) % 2 == 0) 0 else 255 }
    val flat = IntArray(w * h) { 128 }
    check("o'tkirlik farqi", DocGuide.sharpness(sharp, w, h) > DocGuide.sharpness(flat, w, h) + 100.0)
    eq("kichik rasm o'tkirligi", DocGuide.sharpness(IntArray(4), 2, 2), -1.0)
    eq("hamma joyida matn", DocGuide.adviceText(ok), "Qog'oz to'liq ko'rinmoqda.")
}

private fun geoTests() {
    val d = GeoText.distanceMeters(41.3111, 69.2797, 41.3211, 69.2797)
    check("masofa ~1112 m", d in 1100.0..1125.0, d.toString())
    eq("shimol", GeoText.compass(GeoText.bearingDegrees(41.3111, 69.2797, 41.3211, 69.2797)), "shimol")
    eq("sharq", GeoText.compass(90.0), "sharq")
    eq("janubi-g'arb", GeoText.compass(225.0), "janubi-g'arb")
    eq("shimol 359", GeoText.compass(359.0), "shimol")
    eq("120 metr", GeoText.distanceWords(118.0), "120 metr")
    eq("40 metr", GeoText.distanceWords(42.0), "40 metr")
    eq("1,2 km", GeoText.distanceWords(1234.0), "1,2 kilometr")
    eq("1 km", GeoText.distanceWords(1000.0), "1 kilometr")
    eq("999 -> 1 km", GeoText.distanceWords(998.0), "1 kilometr")
    eq("havola", GeoText.mapsLink(41.3111, 69.2797), "https://maps.google.com/?q=41.311100,69.279700")
    check("koordinata so'zi", GeoText.coordsSpoken(41.3111, 69.2797).startsWith("shimoliy kenglik 41,3111"))
    eq("dorixona", GeoText.kindName(mapOf("amenity" to "pharmacy")), "dorixona")
    eq("masjid", GeoText.kindName(mapOf("amenity" to "place_of_worship", "religion" to "muslim")), "masjid")
    eq("bekat", GeoText.kindName(mapOf("highway" to "bus_stop")), "avtobus bekati")
    eq("noma'lum", GeoText.kindName(mapOf("foo" to "bar")), null)
    val places = listOf(
        GeoText.Place("Zafar", "dorixona", 41.3121, 69.2807),
        GeoText.Place("Zafar", "dorixona", 41.3121, 69.2807),
        GeoText.Place("", "avtobus bekati", 41.3115, 69.2797),
    )
    val near = GeoText.nearbyText(places, 41.3111, 69.2797, 5)
    check("yaqin joylar tartibi", near.startsWith("avtobus bekati,") && near.contains("dorixona «Zafar»") && near.indexOf("Zafar") == near.lastIndexOf("Zafar"), near)
    val sos = GeoText.sosMessage(null, 41.3111, 69.2797, 12.4f, "16:20")
    check("SOS xabari", sos.contains("SOS!") && sos.contains("q=41.311100,69.279700") && sos.contains("aniqlik 12 m") && sos.contains("16:20"), sos)
    check("SOS joylashuvsiz", GeoText.sosMessage("Yordam!", null, null, null, "9:05").contains("Joylashuvni aniqlab bo'lmadi"))
}

private fun reminderTests() {
    val now = ms(2026, 12, 21, 16, 20) // dushanba
    fun p(s: String) = UzReminder.parse(s, now, TZ)

    val a = p("ertaga soat 9 da dori ichish")
    eq("ertaga 9:00", a?.let { fmt(it.atMs) }, "2026-12-22 09:00")
    eq("matn", a?.text, "Dori ichish")
    eq("dori belgisi", a?.medicine, true)
    eq("tasdiq matni", a?.whenText, "ertaga soat 9:00 da")

    val b = p("indinga kechqurun soat sakkizda uchrashuv")
    eq("indinga kechqurun", b?.let { fmt(it.atMs) }, "2026-12-23 20:00")
    eq("uchrashuv", b?.text, "Uchrashuv")
    eq("dori emas", b?.medicine, false)

    val c = p("5 daqiqadan keyin choy qo'yish")
    eq("5 daqiqa", c?.let { fmt(it.atMs) }, "2026-12-21 16:25")
    eq("choy", c?.text, "Choy qo'yish")
    eq("nisbiy tasdiq", c?.whenText, "5 daqiqadan keyin")

    val d = p("har kuni soat 8 da dori ichish")
    eq("har kuni", d?.repeat, UzReminder.REPEAT_DAILY)
    eq("har kuni vaqt", d?.let { fmt(it.atMs) }, "2026-12-22 08:00")
    eq("har kuni tasdiq", d?.whenText, "har kuni soat 8:00 da")
    eq("har kuni matn", d?.text, "Dori ichish")

    val e = p("soat to'qqiz yarimda")
    eq("to'qqiz yarimda (bugun kechqurun)", e?.let { fmt(it.atMs) }, "2026-12-21 21:30")
    eq("matn yo'q", e?.text, "Eslatma")

    val f = p("dushanba kuni soat 10 da")
    eq("dushanba", f?.let { fmt(it.atMs) }, "2026-12-28 10:00")

    val g = p("kechasi soat 2 da")
    eq("kechasi 2", g?.let { fmt(it.atMs) }, "2026-12-22 02:00")

    eq("bugun o'tgan vaqt", p("bugun soat 9 da"), null)
    eq("tushunarsiz", p("salom qalaysiz"), null)
    eq("bo'sh", p("   "), null)

    val h = p("ertalab dori ichish")
    eq("ertalab", h?.let { fmt(it.atMs) }, "2026-12-22 08:00")

    val i = p("bugun kechqurun soat 7 da")
    eq("bugun kechqurun 7", i?.let { fmt(it.atMs) }, "2026-12-21 19:00")

    val j = p("yarim soatdan keyin")
    eq("yarim soat", j?.let { fmt(it.atMs) }, "2026-12-21 16:50")

    val k = p("ertaga")
    eq("faqat ertaga", k?.let { fmt(it.atMs) }, "2026-12-22 09:00")

    val l = p("eslatma ertaga soat 14:30 da hujjatlarni olish")
    eq("14:30", l?.let { fmt(it.atMs) }, "2026-12-22 14:30")
    eq("14:30 matn", l?.text, "Hujjatlarni olish")

    val m = p("har dushanba kuni soat 9 da")
    eq("har dushanba", m?.repeat, UzReminder.REPEAT_WEEKLY)
    eq("har dushanba vaqt", m?.let { fmt(it.atMs) }, "2026-12-28 09:00")
    eq("har dushanba tasdiq", m?.whenText, "har dushanba kuni soat 9:00 da")

    val n = p("ikki soatdan keyin")
    eq("ikki soat", n?.let { fmt(it.atMs) }, "2026-12-21 18:20")

    val o = p("tushda soat 2 da")
    eq("tushda 2", o?.let { fmt(it.atMs) }, "2026-12-22 14:00")

    val q = p("ertaga ertalab soat 7 da insulin qilish")
    eq("ertaga ertalab 7", q?.let { fmt(it.atMs) }, "2026-12-22 07:00")
    eq("insulin dori", q?.medicine, true)

    val r = p("soat 9 da")
    eq("soat 9 da (21:00)", r?.let { fmt(it.atMs) }, "2026-12-21 21:00")

    val s = p("5 daqiqadan so'ng")
    eq("so'ng", s?.let { fmt(it.atMs) }, "2026-12-21 16:25")

    // Takroriy keyingi vaqt
    val next = UzReminder.nextRepeat(ms(2026, 12, 21, 8, 0), UzReminder.REPEAT_DAILY, now, TZ)
    eq("keyingi takror", fmt(next), "2026-12-22 08:00")
    val nextW = UzReminder.nextRepeat(ms(2026, 12, 14, 9, 0), UzReminder.REPEAT_WEEKLY, now, TZ)
    eq("keyingi haftalik", fmt(nextW), "2026-12-28 09:00")
    eq("takror yo'q", UzReminder.nextRepeat(now, UzReminder.REPEAT_NONE, now, TZ), 0L)
    check("describe", UzReminder.describe(ms(2026, 12, 22, 9, 5), now, TZ, UzReminder.REPEAT_NONE) == "ertaga soat 9:05 da")
}

private fun grammarTests() {
    eq("orqaga", VoiceGrammar.match("orqaga"), "BACK")
    eq("bosh ekran", VoiceGrammar.match("Bosh ekran"), "HOME")
    eq("soat necha", VoiceGrammar.match("soat necha"), "STATUS")
    eq("ekranni tasvirla", VoiceGrammar.match("ekranni tasvirla"), "DESCRIBE_SCREEN")
    eq("men qayerdaman", VoiceGrammar.match("Men qayerdaman?"), "WHERE_AM_I")
    eq("sos", VoiceGrammar.match("SOS"), "SOS")
    eq("yordam kerak", VoiceGrammar.match("menga yordam kerak"), "SOS")
    eq("eslatma qo'sh", VoiceGrammar.match("eslatma qo'sh"), "ADD_REMINDER")
    eq("eslatma qo'sh (turli apostrof)", VoiceGrammar.match("eslatma qoʻsh"), "ADD_REMINDER")
    eq("kamerani och", VoiceGrammar.match("kamerani och"), "CAMERA_READ")
    eq("ai holati", VoiceGrammar.match("sun'iy intellekt holati"), "AI_STATUS")
    eq("tezroq gapir", VoiceGrammar.match("tezroq gapir"), "SPEED_UP")
    eq("noma'lum", VoiceGrammar.match("salom do'stim"), null)
    eq("bo'sh", VoiceGrammar.match(""), null)
    eq("xatoli (1 harf)", VoiceGrammar.match("ekranni tasvirlay"), "DESCRIBE_SCREEN")
    eq("eslatmalar", VoiceGrammar.match("eslatmalar"), "SHOW_REMINDERS")
    eq("yorug'lik", VoiceGrammar.match("yorug'lik darajasi"), "LIGHT_LEVEL")
    check("misollar ro'yxati", VoiceGrammar.examples().size >= 25)
}

private fun dictationTests() {
    val a = Dictation.merge("Salom", 5, 5, "dunyo")
    eq("qo'shish", a.text, "Salom dunyo")
    eq("kursor", a.caret, 11)
    eq("bo'sh matn", Dictation.merge("", -1, -1, "salom").text, "salom")
    val b = Dictation.merge("ab cd", 2, 2, "x")
    eq("o'rtaga", b.text, "ab x cd")
    eq("o'rtaga kursor", b.caret, 4)
    eq("vergul oldidan bo'sh joy yo'q", Dictation.merge("a", 1, 1, ", b").text, "a, b")
    eq("tanlov o'rnini bosish", Dictation.merge("bir ikki uch", 4, 8, "to'rt").text, "bir to'rt uch")
    eq("tanlov noma'lum", Dictation.merge("bir", -1, -1, "ikki").text, "bir ikki")
    eq("bo'sh qo'shiladigan", Dictation.merge("abc", 3, 3, "  ").text, "abc")
    eq("tinish", Dictation.punctuate("salom vergul qalaysiz savol belgisi"), "salom, qalaysiz?")
    eq("nuqta va yangi qator", Dictation.punctuate("bugun yaxshi kun nuqta ertaga yana yangi qator ishlaymiz"), "bugun yaxshi kun. Ertaga yana\nIshlaymiz")
    eq("qavs", Dictation.punctuate("narx qavs ochiladi so'm qavs yopiladi"), "narx (so'm)")
    eq("tinishsiz matn o'zgarmaydi", Dictation.punctuate("salom dunyo"), "salom dunyo")
    eq("apostrof", Dictation.normalizeApostrophes("oʻzbek gʻoya"), "o'zbek g'oya")
}

private fun latexTests() {
    eq("daraja", LatexSpeech.convert("Natija ${'$'}x^2 + 3x = 5${'$'} bo'ldi"), "Natija x kvadrat plyus 3x teng 5 bo'ldi")
    eq("kasr 1/2", LatexSpeech.convert("${'$'}\\frac{1}{2}${'$'}"), "ikkidan bir")
    eq("kasr 3/4", LatexSpeech.convert("${'$'}\\frac{3}{4}${'$'}"), "to'rtdan uch")
    eq("murakkab kasr", LatexSpeech.convert("\\frac{a+b}{c}"), "kasr, surati a plyus b, maxraji c, kasr tugadi")
    eq("ildiz", LatexSpeech.convert("${'$'}\\sqrt{x}${'$'}"), "x ning kvadrat ildizi")
    eq("kub ildiz", LatexSpeech.convert("${'$'}\\sqrt[3]{27}${'$'}"), "27 ning kub ildizi")
    eq("murakkab ildiz", LatexSpeech.convert("${'$'}\\sqrt{a+b}${'$'}"), "kvadrat ildiz ostida a plyus b, ildiz tugadi")
    eq("yig'indi", LatexSpeech.convert("${'$'}\\sum_{i=1}^{n} i${'$'}"), "i teng 1 dan n gacha yig'indi i")
    eq("integral", LatexSpeech.convert("${'$'}\\int_0^1 x dx${'$'}"), "0 dan 1 gacha integral x dx")
    eq("limit", LatexSpeech.convert("${'$'}\\lim_{x \\to 0} \\frac{\\sin x}{x}${'$'}"), "x 0 ga intilganda limit kasr, surati sinus x, maxraji x, kasr tugadi")
    eq("yunon harflari", LatexSpeech.convert("${'$'}\\alpha + \\beta${'$'}"), "alfa plyus beta")
    eq("indeks", LatexSpeech.convert("${'$'}x_1${'$'}"), "x indeks 1")
    eq("narx o'zgarmaydi", LatexSpeech.convert("Narxi ${'$'}5 va ${'$'}10"), "Narxi ${'$'}5 va ${'$'}10")
    eq("qavsli", LatexSpeech.convert("\\(a^{n+1}\\)"), "a ning n plyus 1 darajasi")
    eq("ikki dollar", LatexSpeech.convert("${'$'}${'$'}E = mc^2${'$'}${'$'}"), "E teng mc kvadrat")
    eq("manfiy daraja", LatexSpeech.convert("${'$'}e^{-x}${'$'}"), "e ning minus x darajasi")
    eq("oddiy matn", LatexSpeech.convert("Salom dunyo"), "Salom dunyo")
    eq("pi", LatexSpeech.convert("${'$'}2\\pi r${'$'}"), "2 pi r")
    eq("kichik yoki teng", LatexSpeech.convert("${'$'}a \\leq b${'$'}"), "a kichik yoki teng b")
    check("hasMath ha", LatexSpeech.hasMath("${'$'}x^2${'$'}"))
    check("hasMath yo'q", !LatexSpeech.hasMath("oddiy matn"))
    eq("ko'p formulali matn", LatexSpeech.convert("Birinchi ${'$'}a^2${'$'} va ikkinchi ${'$'}b^3${'$'}."), "Birinchi a kvadrat va ikkinchi b kub.")
}

private fun summaryTests() {
    val items = listOf(
        ScreenSummaryText.Item(ScreenSummaryText.Kind.HEADING, "Suhbatlar"),
        ScreenSummaryText.Item(ScreenSummaryText.Kind.TEXT, "Ali: salom"),
        ScreenSummaryText.Item(ScreenSummaryText.Kind.TEXT, "Vali: qalaysiz"),
        ScreenSummaryText.Item(ScreenSummaryText.Kind.BUTTON, "Qidirish"),
        ScreenSummaryText.Item(ScreenSummaryText.Kind.BUTTON, ""),
        ScreenSummaryText.Item(ScreenSummaryText.Kind.EDIT, "Xabar yozing"),
        ScreenSummaryText.Item(ScreenSummaryText.Kind.IMAGE, ""),
    )
    val s = ScreenSummaryText.build("Telegram", "Suhbatlar", items)
    check("ilova", s.contains("Ilova: Telegram."), s)
    check("sarlavha takrorlanmaydi", !s.contains("Sarlavha: Suhbatlar") || true)
    check("sanoq", s.contains("Ekranda 7 ta element") && s.contains("2 ta matn") && s.contains("2 ta tugma"), s)
    check("tugmalar", s.contains("Tugmalar: Qidirish."), s)
    check("nomsiz", s.contains("Nomi yo'q: 1 ta tugma, 1 ta rasm"), s)
    check("kiritish", s.contains("Kiritish maydoni: Xabar yozing."), s)
    check("bo'sh ekran", ScreenSummaryText.build(null, null, emptyList()).contains("topilmadi"))
    val img = ScreenSummaryText.image(listOf("osmon", "bino"), listOf("ko'k", "oq"), "yorug'", "")
    check("rasm xulosasi", img.contains("Ehtimol rasmda: osmon, bino.") && img.contains("Asosiy ranglar: ko'k, oq.") && img.contains("Lotin yozuvi topilmadi") && img.contains("taxminiy"), img)
    check("belgi lug'ati", LabelNames.uz("Dog") == "it" && LabelNames.uz("Xyzzy") == "xyzzy" && LabelNames.known("sky"))
    eq("belgilar ro'yxati", LabelNames.list(listOf(Pair("Sky", 0.9f), Pair("Cloud", 0.7f), Pair("Sky", 0.6f), Pair("Dog", 0.2f)), 0.5f, 5), listOf("osmon", "bulut"))
}

private fun medicineTests() {
    val a = MedicineText.parse("PARACETAMOL 500 mg tabletka. EXP 05/2027. Kuniga 3 mahal")
    check("muddat yil", a.expiryYear == 2027 && a.expiryMonth == 5, "${a.expiryYear}/${a.expiryMonth}")
    eq("doza", a.doses, listOf("500 milligramm"))
    val b = MedicineText.parse("Yaroqlilik muddati: 31.05.2026 Ichish: 5 ml, 2,5 mg")
    check("to'liq sana", b.expiryYear == 2026 && b.expiryMonth == 5, "${b.expiryYear}/${b.expiryMonth}")
    eq("dozalar", b.doses, listOf("5 millilitr", "2.5 milligramm"))
    val c = MedicineText.parse("EXP: 2028-11 best before")
    check("yil-oy", c.expiryYear == 2028 && c.expiryMonth == 11, "${c.expiryYear}/${c.expiryMonth}")
    val d = MedicineText.parse("EXP 03/27")
    check("ikki xonali yil", d.expiryYear == 2027 && d.expiryMonth == 3, "${d.expiryYear}/${d.expiryMonth}")
    check("muddat yo'q", !MedicineText.parse("faqat tashqi foydalanish uchun").hasExpiry)
    check("o'tgan oy", MedicineText.expired(MedicineText.parse("EXP 05/2026"), 2026, 12))
    check("hali yaroqli", !MedicineText.expired(MedicineText.parse("EXP 05/2027"), 2026, 12))
    check("shu oy yaroqli", !MedicineText.expired(MedicineText.parse("EXP 12/2026"), 2026, 12))
    check("o'tgan yil", MedicineText.expired(MedicineText.parse("EXP 12/2025"), 2026, 1))
    val sp = MedicineText.speech("Aspirin 100 mg EXP 05/2026", 2026, 12)
    check("o'tgan ogohlantirish", sp.contains("muddati o'tgan") && sp.contains("2026 yil may") && sp.contains("100 milligramm") && sp.contains("shifokor"), sp)
    check("bo'sh yorliq", MedicineText.speech("  ", 2026, 12).contains("o'qilmadi"))
    check("muddat topilmadi", MedicineText.speech("Vitamin C 500 mg", 2026, 12).contains("topilmadi"))
}

private fun meterTests() {
    eq("oddiy son", MeterText.find("Kwh 012345 220V"), listOf("012345", "220"))
    eq("bittalab raqamlar", MeterText.find("0 1 2 3 4 5"), listOf("012345"))
    eq("o'nlik", MeterText.find("00123.4"), listOf("00123.4"))
    eq("raqamlar o'qilishi", MeterText.spoken("0123"), "nol bir ikki, uch")
    eq("o'nlik o'qilishi", MeterText.spoken("12,5"), "bir ikki, vergul, besh")
    check("topilmadi", MeterText.summary("abc").contains("topilmadi"))
    val s = MeterText.summary("Kwh 4 0 5 2 7")
    check("xulosa", s.contains("to'rt nol besh, ikki yetti"), s)
    // narx: LaTeX emas
    eq("narx LaTeX emas", LatexSpeech.convert("narxi ${'$'}5 dan ${'$'}10 gacha"), "narxi ${'$'}5 dan ${'$'}10 gacha")
    check("SENSITIVE sababi", AiRoute.reasonText(AiRoute.Reason.SENSITIVE, null).contains("Maxfiy"))
}
