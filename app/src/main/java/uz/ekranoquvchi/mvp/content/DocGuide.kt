package uz.ekranoquvchi.mvp.content

/**
 * Hujjat o'qish yo'riqchisi (v45): suratdan keyin "qog'oz to'liq ko'rinmoqda / chap burchak yo'q" kabi maslahat beradi.
 * Matn qutilari (ML Kit qatorlari) suratning chetiga tegib turgan bo'lsa, qog'oz kesilgan hisoblanadi.
 * Tarmoqsiz, Android'siz: oddiy JVM'da sinaladi. Jonli (kamera ko'rinishi bilan) yo'riqchi keyingi versiyada.
 */
object DocGuide {
    class Box(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        val height: Int get() = bottom - top
    }

    class Report(val problems: List<String>, val cut: Boolean) {
        val ok: Boolean get() = problems.isEmpty()
    }

    /**
     * @param lines matn qatorlarining qutilari (surat piksellarida)
     * @param meanLuma suratning o'rtacha yorqinligi (0..255)
     * @param sharpness o'tkirlik bahosi ([sharpness] funksiyasi); xira suratda kichik
     */
    fun check(width: Int, height: Int, lines: List<Box>, meanLuma: Double, sharpness: Double): Report {
        val problems = ArrayList<String>()
        var cut = false
        if (width <= 0 || height <= 0) return Report(listOf("Surat ochilmadi."), false)
        if (meanLuma < 50.0) problems.add("Yorug'lik yetarli emas: chiroqni yoqing yoki yorug' joyga o'ting.")
        if (lines.isEmpty()) {
            problems.add("Matn topilmadi: qog'ozni to'g'ri tuting va yorug'likni oshiring.")
            if (sharpness in 0.0..BLUR_BELOW) problems.add("Surat xira ko'rinadi: telefonni qimirlatmasdan qayta oling.")
            return Report(problems, false)
        }
        val mx = maxOf(4, (width * 0.015).toInt())
        val my = maxOf(4, (height * 0.015).toInt())
        var left = false
        var right = false
        var top = false
        var bottom = false
        for (b in lines) {
            if (b.left <= mx) left = true
            if (b.right >= width - mx) right = true
            if (b.top <= my) top = true
            if (b.bottom >= height - my) bottom = true
        }
        // Qatorlar to'liq kenglikda bo'lsa (har bir qator ikki chetga tegsa), bu kesilish emas, balki qog'ozga juda yaqinlik
        val spansWidth = left && right
        val spansHeight = top && bottom
        if (spansWidth && spansHeight) {
            problems.add("Qog'ozga juda yaqin: telefonni biroz uzoqlashtiring, shunda butun varaq ko'rinadi.")
            cut = true
        } else {
            if (left) {
                problems.add("Matn chap chetda kesilgan ko'rinadi: telefonni chapga siljiting.")
                cut = true
            }
            if (right) {
                problems.add("Matn o'ng chetda kesilgan ko'rinadi: telefonni o'ngga siljiting.")
                cut = true
            }
            if (top) {
                problems.add("Matn yuqorida kesilgan ko'rinadi: telefonni yuqoriga siljiting.")
                cut = true
            }
            if (bottom) {
                problems.add("Matn pastda kesilgan ko'rinadi: telefonni pastga siljiting.")
                cut = true
            }
        }
        val heights = lines.map { it.height }.filter { it > 0 }.sorted()
        if (heights.isNotEmpty()) {
            val median = heights[heights.size / 2]
            if (median < height * 0.012) problems.add("Yozuv juda mayda: telefonni qog'ozga yaqinlashtiring.")
        }
        if (sharpness in 0.0..BLUR_BELOW) problems.add("Surat biroz xira bo'lishi mumkin: telefonni qimirlatmasdan qayta oling.")
        return Report(problems, cut)
    }

    /** Bu qiymatdan kichik o'tkirlik "xira" hisoblanadi (taxminiy chegara, telefonda sinab ko'rilishi kerak). */
    const val BLUR_BELOW = 35.0

    /**
     * O'tkirlik bahosi: kulrang rasmning (kichraytirilgan) Laplas operatori dispersiyasi. [gray] 0..255 qiymatlar, qator-qator.
     * Xira suratda chegaralar yumshoq bo'lgani uchun dispersiya kichik. Juda kichik rasm uchun -1.
     */
    fun sharpness(gray: IntArray, w: Int, h: Int): Double {
        if (w < 8 || h < 8 || gray.size < w * h) return -1.0
        var sum = 0.0
        var sumSq = 0.0
        var n = 0
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val i = y * w + x
                val lap = 4 * gray[i] - gray[i - 1] - gray[i + 1] - gray[i - w] - gray[i + w]
                sum += lap
                sumSq += lap.toDouble() * lap
                n++
            }
        }
        if (n == 0) return -1.0
        val mean = sum / n
        return sumSq / n - mean * mean
    }

    /** Xabar matni: avval maslahat (bo'lsa), keyin tavsiya. */
    fun adviceText(r: Report): String =
        if (r.ok) "Qog'oz to'liq ko'rinmoqda." else r.problems.joinToString(" ")
}
