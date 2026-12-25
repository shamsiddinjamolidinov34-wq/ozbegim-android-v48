package uz.ekranoquvchi.mvp.content

/**
 * Internetsiz tavsif matnlari (v45): ekran xulosasi (ilova, sarlavha, tugmalar, matn) va rasm xulosasi (belgilar, ranglar,
 * yorug'lik, topilgan yozuv). Tarmoqsiz, Android'siz: oddiy JVM'da sinaladi.
 */
object ScreenSummaryText {
    enum class Kind { TEXT, HEADING, BUTTON, EDIT, CHECK, IMAGE, LINK }

    /** [text] bo'sh bo'lsa, element nomsiz hisoblanadi (rasm yoki tugma uchun ahamiyatli). */
    class Item(val kind: Kind, val text: String)

    private const val MAX_TEXT = 110

    private fun clip(s: String): String {
        val t = s.replace(Regex("\\s+"), " ").trim()
        return if (t.length <= MAX_TEXT) t else t.substring(0, MAX_TEXT).trimEnd() + "..."
    }

    private fun unique(list: List<String>, limit: Int): List<String> {
        val out = ArrayList<String>()
        for (s in list) {
            val c = clip(s)
            if (c.isNotEmpty() && c !in out) out.add(c)
            if (out.size >= limit) break
        }
        return out
    }

    /** Ekranning qisqa, tartibli xulosasi. Ikkala ro'yxat ham ekrandagi o'qish tartibida bo'lishi kerak. */
    fun build(app: String?, title: String?, items: List<Item>): String {
        val sb = StringBuilder("Qurilmada tavsiflandi, internetsiz. ")
        if (!app.isNullOrBlank()) sb.append("Ilova: ").append(clip(app)).append(". ")
        if (!title.isNullOrBlank() && title != app) sb.append("Sarlavha: ").append(clip(title)).append(". ")
        if (items.isEmpty()) {
            sb.append("Ekranda o'qiladigan element topilmadi. Ekran rasm yoki o'yin bo'lishi mumkin.")
            return sb.toString().trim()
        }
        val texts = items.filter { it.kind == Kind.TEXT }
        val heads = items.filter { it.kind == Kind.HEADING }
        val buttons = items.filter { it.kind == Kind.BUTTON && it.text.isNotBlank() }
        val edits = items.filter { it.kind == Kind.EDIT }
        val checks = items.filter { it.kind == Kind.CHECK && it.text.isNotBlank() }
        val links = items.filter { it.kind == Kind.LINK }
        val images = items.filter { it.kind == Kind.IMAGE }
        val unlabeledButtons = items.count { it.kind == Kind.BUTTON && it.text.isBlank() }
        val unlabeledImages = images.count { it.text.isBlank() }

        val counts = ArrayList<String>()
        if (texts.isNotEmpty()) counts.add("${texts.size} ta matn")
        val buttonTotal = items.count { it.kind == Kind.BUTTON }
        if (buttonTotal > 0) counts.add("$buttonTotal ta tugma")
        if (edits.isNotEmpty()) counts.add("${edits.size} ta kiritish maydoni")
        if (checks.isNotEmpty()) counts.add("${checks.size} ta belgilash tugmasi")
        if (links.isNotEmpty()) counts.add("${links.size} ta havola")
        if (images.isNotEmpty()) counts.add("${images.size} ta rasm")
        sb.append("Ekranda ").append(items.size).append(" ta element: ").append(counts.joinToString(", ")).append(". ")

        val h = unique(heads.map { it.text }, 4)
        if (h.isNotEmpty()) sb.append("Sarlavhalar: ").append(h.joinToString("; ")).append(". ")
        val t = unique(texts.map { it.text }, 6)
        if (t.isNotEmpty()) sb.append("Asosiy matn: ").append(t.joinToString("; ")).append(". ")
        val b = unique(buttons.map { it.text }, 10)
        if (b.isNotEmpty()) sb.append("Tugmalar: ").append(b.joinToString(", ")).append(". ")
        val e = unique(edits.map { it.text }, 3)
        if (edits.isNotEmpty()) {
            sb.append("Kiritish maydoni").append(if (e.isNotEmpty()) ": " + e.joinToString(", ") else "").append(". ")
        }
        val c = unique(checks.map { it.text }, 4)
        if (c.isNotEmpty()) sb.append("Belgilash: ").append(c.joinToString(", ")).append(". ")
        if (unlabeledButtons > 0 || unlabeledImages > 0) {
            val parts = ArrayList<String>()
            if (unlabeledButtons > 0) parts.add("$unlabeledButtons ta tugma")
            if (unlabeledImages > 0) parts.add("$unlabeledImages ta rasm")
            sb.append("Nomi yo'q: ").append(parts.joinToString(", ")).append(". ")
        }
        return sb.toString().trim()
    }

    /**
     * Rasm xulosasi. [ocrText] null: yozuv qidirilmadi; bo'sh: topilmadi. Aniqligi sun'iy intellektdan past ekani aytiladi.
     */
    fun image(labels: List<String>, colors: List<String>, light: String?, ocrText: String?): String {
        val sb = StringBuilder("Qurilmada tavsiflandi, internetsiz. ")
        if (!light.isNullOrBlank()) sb.append("Yorug'lik: ").append(light).append(". ")
        if (colors.isNotEmpty()) sb.append("Asosiy ranglar: ").append(colors.joinToString(", ")).append(". ")
        if (labels.isNotEmpty()) sb.append("Ehtimol rasmda: ").append(labels.joinToString(", ")).append(". ")
        else sb.append("Rasmdagi narsalarni aniqlab bo'lmadi. ")
        if (ocrText != null) {
            val t = ocrText.replace(Regex("\\s+"), " ").trim()
            if (t.isEmpty()) {
                sb.append("Lotin yozuvi topilmadi. ")
            } else {
                sb.append("Topilgan yozuv: ").append(if (t.length > 600) t.substring(0, 600).trimEnd() + "..." else t).append(". ")
            }
        }
        sb.append("Bu taxminiy tavsif, aniqligi sun'iy intellektdan past.")
        return sb.toString().trim()
    }
}
