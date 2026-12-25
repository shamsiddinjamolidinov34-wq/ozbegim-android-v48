package uz.ekranoquvchi.mvp.content

import java.util.Locale

/**
 * ML Kit rasm belgilari (inglizcha) uchun o'zbekcha nomlar (v45): internetsiz rasm tavsifi.
 * Lug'at eng ko'p uchraydigan belgilarni qamrab oladi; lug'atda yo'q belgi inglizcha qoladi (ovoz uni o'z tilida o'qiydi).
 * Tarmoqsiz, Android'siz. O'zbekcha nomlar taxminiy: lingvist bilan tasdiqlanishi kerak.
 */
object LabelNames {
    private val UZ: Map<String, String> = mapOf(
        "person" to "odam", "selfie" to "selfi", "smile" to "tabassum", "face" to "yuz", "hair" to "soch", "skin" to "teri",
        "hand" to "qo'l", "finger" to "barmoq", "eye" to "ko'z", "glasses" to "ko'zoynak", "hat" to "shlyapa",
        "child" to "bola", "baby" to "chaqaloq", "crowd" to "olomon", "team" to "jamoa",
        "clothing" to "kiyim", "dress" to "ko'ylak", "shirt" to "ko'ylak", "jeans" to "jinsi", "shoe" to "poyabzal",
        "footwear" to "poyabzal", "bag" to "sumka", "jacket" to "kurtka", "sleeve" to "yeng", "suit" to "kostyum",
        "cat" to "mushuk", "dog" to "it", "bird" to "qush", "fish" to "baliq", "horse" to "ot", "cow" to "sigir",
        "sheep" to "qo'y", "animal" to "hayvon", "pet" to "uy hayvoni", "insect" to "hasharot", "butterfly" to "kapalak",
        "flower" to "gul", "plant" to "o'simlik", "tree" to "daraxt", "grass" to "o'tloq", "leaf" to "barg",
        "fruit" to "meva", "vegetable" to "sabzavot", "food" to "ovqat", "dish" to "taom", "cuisine" to "taom",
        "meal" to "ovqat", "bread" to "non", "cake" to "tort", "pizza" to "pitsa", "coffee" to "qahva", "tea" to "choy",
        "drink" to "ichimlik", "beverage" to "ichimlik", "water" to "suv", "bottle" to "shisha", "cup" to "piyola",
        "tableware" to "idish-tovoq", "plate" to "likopcha", "bowl" to "kosa", "glass" to "stakan", "fork" to "vilka",
        "spoon" to "qoshiq", "knife" to "pichoq", "kitchen" to "oshxona", "cookware and bakeware" to "oshxona idishlari",
        "apple" to "olma", "banana" to "banan", "orange" to "apelsin", "tomato" to "pomidor", "potato" to "kartoshka",
        "table" to "stol", "chair" to "stul", "furniture" to "mebel", "sofa" to "divan", "couch" to "divan", "bed" to "karavot",
        "shelf" to "javon", "cabinet" to "shkaf", "room" to "xona", "living room" to "mehmonxona", "bedroom" to "yotoqxona",
        "floor" to "pol", "flooring" to "pol", "wall" to "devor", "ceiling" to "shift", "door" to "eshik", "window" to "deraza",
        "curtain" to "parda", "lamp" to "chiroq", "light" to "yorug'lik", "light fixture" to "chiroq", "carpet" to "gilam",
        "rug" to "gilam", "pillow" to "yostiq", "interior design" to "xona jihozi", "house" to "uy", "home" to "uy",
        "building" to "bino", "tower" to "minora", "bridge" to "ko'prik", "street" to "ko'cha", "road" to "yo'l",
        "road surface" to "yo'l qoplamasi", "asphalt" to "asfalt", "sidewalk" to "yo'lka", "city" to "shahar",
        "urban area" to "shahar hududi", "neighbourhood" to "mahalla", "town" to "shaharcha", "architecture" to "me'moriy bino",
        "mosque" to "masjid", "place of worship" to "ibodatxona", "monument" to "yodgorlik", "landmark" to "diqqatga sazovor joy",
        "car" to "avtomobil", "vehicle" to "transport vositasi", "bus" to "avtobus", "truck" to "yuk mashinasi",
        "bicycle" to "velosiped", "motorcycle" to "mototsikl", "train" to "poyezd", "airplane" to "samolyot", "aircraft" to "samolyot",
        "boat" to "qayiq", "ship" to "kema", "wheel" to "g'ildirak", "tire" to "shina", "automotive" to "avtomobil qismi",
        "license plate" to "davlat raqami", "traffic" to "yo'l harakati", "traffic light" to "svetofor", "sign" to "belgi",
        "signage" to "yozuv lavha", "poster" to "afisha", "banner" to "banner", "billboard" to "reklama taxtasi",
        "sky" to "osmon", "cloud" to "bulut", "sun" to "quyosh", "sunset" to "quyosh botishi", "sunrise" to "tong",
        "mountain" to "tog'", "hill" to "tepalik", "river" to "daryo", "lake" to "ko'l", "sea" to "dengiz", "beach" to "plyaj",
        "sand" to "qum", "rock" to "tosh", "snow" to "qor", "forest" to "o'rmon", "field" to "dala", "garden" to "bog'",
        "park" to "park", "landscape" to "manzara", "nature" to "tabiat", "night" to "tun", "darkness" to "qorong'ilik",
        "phone" to "telefon", "mobile phone" to "telefon", "smartphone" to "smartfon", "gadget" to "qurilma",
        "computer" to "kompyuter", "laptop" to "noutbuk", "keyboard" to "klaviatura", "mouse" to "sichqoncha",
        "screen" to "ekran", "display" to "ekran", "television" to "televizor", "monitor" to "monitor", "camera" to "kamera",
        "remote control" to "pult", "electronics" to "elektronika", "cable" to "kabel", "battery" to "batareya",
        "clock" to "soat", "watch" to "soat", "wristwatch" to "qo'l soati", "jewellery" to "taqinchoq", "ring" to "uzuk",
        "book" to "kitob", "paper" to "qog'oz", "document" to "hujjat", "text" to "yozuv", "font" to "shrift",
        "handwriting" to "qo'lyozma", "pen" to "ruchka", "pencil" to "qalam", "newspaper" to "gazeta", "magazine" to "jurnal",
        "money" to "pul", "cash" to "naqd pul", "currency" to "valyuta", "banknote" to "banknota", "coin" to "tanga",
        "card" to "karta", "box" to "quti", "package" to "o'ram", "packaging" to "qadoq", "label" to "yorliq",
        "product" to "mahsulot", "bottle cap" to "qopqoq", "medicine" to "dori", "pill" to "tabletka", "tablet" to "tabletka",
        "toy" to "o'yinchoq", "ball" to "to'p", "football" to "futbol to'pi", "sport" to "sport", "stadium" to "stadion",
        "tool" to "asbob", "key" to "kalit", "lock" to "qulf", "scissors" to "qaychi", "umbrella" to "soyabon",
        "mirror" to "oyna", "bathroom" to "hammom", "toilet" to "hojatxona", "sink" to "yuvinish havzasi", "tap" to "jo'mrak",
        "stairs" to "zina", "staircase" to "zina", "fence" to "to'siq", "gate" to "darvoza", "roof" to "tom",
        "shop" to "do'kon", "supermarket" to "supermarket", "market" to "bozor", "restaurant" to "restoran", "cafe" to "kafe",
        "office" to "ofis", "classroom" to "sinf xonasi", "school" to "maktab", "hospital" to "kasalxona",
        "fire" to "olov", "smoke" to "tutun", "event" to "tadbir", "party" to "ziyofat", "wedding" to "to'y",
        "screenshot" to "ekran surati", "pattern" to "naqsh", "art" to "san'at", "painting" to "rasm", "drawing" to "chizma",
        "illustration" to "tasvir", "graphics" to "grafika", "logo" to "logotip", "symbol" to "belgi",
    )

    /** Belgining o'zbekcha nomi; lug'atda yo'q bo'lsa inglizcha (kichik harfda). */
    fun uz(label: String): String {
        val k = label.trim().lowercase(Locale.ROOT)
        return UZ[k] ?: k
    }

    /** Lug'atda bormi. */
    fun known(label: String): Boolean = UZ.containsKey(label.trim().lowercase(Locale.ROOT))

    /** Aniqlik bo'yicha tartiblangan belgilardan takrorlarsiz ro'yxat (o'zbekcha nomlari). */
    fun list(labels: List<Pair<String, Float>>, minConfidence: Float, limit: Int): List<String> {
        val out = ArrayList<String>()
        for ((name, conf) in labels.sortedByDescending { it.second }) {
            if (conf < minConfidence) continue
            val u = uz(name)
            if (u !in out) out.add(u)
            if (out.size >= limit) break
        }
        return out
    }
}
