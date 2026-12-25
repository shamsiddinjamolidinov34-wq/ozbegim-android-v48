package uz.ekranoquvchi.mvp.content

import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * «Men qayerdaman» va SOS uchun joylashuv matnlari (v45): masofa, yo'nalish, yaqin atrofdagi joylar ro'yxati, SOS xabari.
 * Tarmoqsiz, Android'siz: oddiy JVM'da sinaladi.
 */
object GeoText {
    private const val EARTH = 6_371_000.0

    class Place(val name: String, val kind: String, val lat: Double, val lon: Double)

    /** Ikki nuqta orasidagi masofa (metr, Haversin formulasi). */
    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val p1 = Math.toRadians(lat1)
        val p2 = Math.toRadians(lat2)
        val dp = p2 - p1
        val dl = Math.toRadians(lon2 - lon1)
        val a = sin(dp / 2) * sin(dp / 2) + cos(p1) * cos(p2) * sin(dl / 2) * sin(dl / 2)
        return 2 * EARTH * atan2(sqrt(a), sqrt(1 - a))
    }

    /** Birinchi nuqtadan ikkinchisiga yo'nalish, shimoldan soat mili bo'ylab 0..360 daraja. */
    fun bearingDegrees(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val p1 = Math.toRadians(lat1)
        val p2 = Math.toRadians(lat2)
        val dl = Math.toRadians(lon2 - lon1)
        val y = sin(dl) * cos(p2)
        val x = cos(p1) * sin(p2) - sin(p1) * cos(p2) * cos(dl)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    /** Sakkiz tomon, o'zbekcha: shimol, shimoli-sharq, sharq... */
    fun compass(bearing: Double): String {
        val names = arrayOf("shimol", "shimoli-sharq", "sharq", "janubi-sharq", "janub", "janubi-g'arb", "g'arb", "shimoli-g'arb")
        val i = (((bearing % 360.0) + 360.0) % 360.0 / 45.0 + 0.5).toInt() % 8
        return names[i]
    }

    /** "120 metr" yoki "1,2 kilometr". */
    fun distanceWords(m: Double): String {
        if (m < 1000.0) {
            val step = if (m < 100.0) 5 else 10
            val r = ((m / step).roundToInt() * step).coerceAtLeast(step)
            if (r < 1000) return "$r metr"
        }
        val km = Math.round(m / 100.0) / 10.0
        return String.format(Locale.US, "%.1f", km).replace('.', ',').removeSuffix(",0") + " kilometr"
    }

    /** Google Xaritalar havolasi (SMS ichida bosiladigan). */
    fun mapsLink(lat: Double, lon: Double): String = String.format(Locale.US, "https://maps.google.com/?q=%.6f,%.6f", lat, lon)

    /** Koordinatalar so'z bilan (manzil topilmaganda). */
    fun coordsSpoken(lat: Double, lon: Double): String {
        val ns = if (lat >= 0) "shimoliy kenglik" else "janubiy kenglik"
        val ew = if (lon >= 0) "sharqiy uzunlik" else "g'arbiy uzunlik"
        return String.format(Locale.US, "%s %.4f, %s %.4f", ns, Math.abs(lat), ew, Math.abs(lon)).replace('.', ',')
    }

    /**
     * OpenStreetMap teglari bo'yicha joy turi (o'zbekcha); tanib bo'lmasa null.
     * [tags] — masalan {"amenity": "pharmacy"}.
     */
    fun kindName(tags: Map<String, String>): String? {
        val amenity = tags["amenity"]
        if (amenity != null) {
            return when (amenity) {
                "pharmacy" -> "dorixona"
                "hospital" -> "kasalxona"
                "clinic" -> "klinika"
                "doctors" -> "shifokor xonasi"
                "dentist" -> "tish shifokori"
                "bank" -> "bank"
                "atm" -> "bankomat"
                "restaurant" -> "restoran"
                "cafe" -> "kafe"
                "fast_food" -> "tezkor ovqat"
                "bus_station" -> "avtovokzal"
                "marketplace" -> "bozor"
                "school" -> "maktab"
                "kindergarten" -> "bolalar bog'chasi"
                "college", "university" -> "o'quv yurti"
                "police" -> "politsiya"
                "post_office" -> "pochta"
                "fuel" -> "yoqilg'i quyish shoxobchasi"
                "toilets" -> "hojatxona"
                "place_of_worship" -> if (tags["religion"] == "muslim") "masjid" else "ibodatxona"
                "drinking_water" -> "ichimlik suvi"
                else -> null
            }
        }
        val shop = tags["shop"]
        if (shop != null) {
            return when (shop) {
                "supermarket" -> "supermarket"
                "convenience", "general", "kiosk" -> "do'kon"
                "mall", "department_store" -> "savdo markazi"
                "bakery" -> "non do'koni"
                "chemist" -> "dorixona"
                "greengrocer" -> "sabzavot do'koni"
                else -> "do'kon"
            }
        }
        if (tags["highway"] == "bus_stop" || tags["public_transport"] == "platform" || tags["public_transport"] == "stop_position") {
            return "avtobus bekati"
        }
        if (tags["railway"] == "subway_entrance") return "metro kirishi"
        if (tags["railway"] == "station" || tags["railway"] == "halt") return "temir yo'l bekati"
        return null
    }

    /**
     * Yaqin atrofdagi joylar ro'yxati: masofa bo'yicha, bir nom ikki marta aytilmaydi, eng ko'pi bilan [limit] ta.
     * Misol: "dorixona «Zafar», 120 metr, shimoli-sharqda".
     */
    fun nearbyText(places: List<Place>, lat: Double, lon: Double, limit: Int): String {
        class Item(val p: Place, val d: Double)
        val items = places.map { Item(it, distanceMeters(lat, lon, it.lat, it.lon)) }.sortedBy { it.d }
        val seen = HashSet<String>()
        val out = ArrayList<String>()
        for (it in items) {
            val key = it.p.kind + "|" + it.p.name
            if (!seen.add(key)) continue
            val dir = compass(bearingDegrees(lat, lon, it.p.lat, it.p.lon))
            val title = if (it.p.name.isBlank()) it.p.kind else it.p.kind + " «" + it.p.name + "»"
            out.add(title + ", " + distanceWords(it.d) + ", " + dir + "da")
            if (out.size >= limit) break
        }
        return out.joinToString(". ")
    }

    /** SOS xabari: ixtiyoriy matn, joylashuv havolasi va aniqlik. */
    fun sosMessage(custom: String?, lat: Double?, lon: Double?, accuracyM: Float?, hhmm: String): String {
        val sb = StringBuilder()
        val base = custom?.trim().orEmpty()
        sb.append(if (base.isEmpty()) "SOS! Menga yordam kerak." else base)
        if (lat != null && lon != null) {
            sb.append(" Joylashuvim: ").append(mapsLink(lat, lon))
            if (accuracyM != null && accuracyM > 0f) sb.append(" (aniqlik ").append(accuracyM.roundToInt()).append(" m)")
        } else {
            sb.append(" Joylashuvni aniqlab bo'lmadi.")
        }
        sb.append(" Vaqt: ").append(hhmm).append(". O'zbegim ilovasi yubordi.")
        return sb.toString()
    }
}
