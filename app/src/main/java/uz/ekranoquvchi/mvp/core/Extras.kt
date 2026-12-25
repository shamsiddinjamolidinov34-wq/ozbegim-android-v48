package uz.ekranoquvchi.mvp.core

import android.os.SystemClock
import uz.ekranoquvchi.mvp.content.SensitiveText

object Extras {
    private val history = ArrayList<String>()
    private var pos = 0
    private var last = 0L
    var replay = false
    private var code: String? = null
    private var codeAt = 0L

    fun add(t: String) {
        if (replay || t.isBlank() || SensitiveText.looksSensitive(t) || history.lastOrNull() == t) return
        history.add(t)
        if (history.size > 50) history.removeAt(0)
    }

    fun previous(): String? {
        val now = SystemClock.uptimeMillis()
        if (now - last > 10_000) pos = history.size
        last = now
        if (pos > 0) pos--
        return history.getOrNull(pos)
    }

    fun catchCode(t: String) {
        if (!SensitiveText.looksSensitive(t)) return
        val all = Regex("(?<![0-9])[0-9]{4,8}(?![0-9])").findAll(t).map { it.value }.toList()
        code = all.firstOrNull { it.length == 6 } ?: all.firstOrNull { it.length == 5 } ?: all.firstOrNull()
        codeAt = SystemClock.elapsedRealtime()
    }

    fun recentCode(): String? = code?.takeIf { SystemClock.elapsedRealtime() - codeAt < 600_000 }

    /** 5 = uzun, 1 = qisqa titrash; 0 = juda qisqa. Guruhlar: soat, daqiqa o'nligi, birligi. */
    fun timePattern(h: Int, m: Int): LongArray {
        val p = arrayListOf(0L)
        for (d in intArrayOf(if (h % 12 == 0) 12 else h % 12, m / 10, m % 10)) {
            if (d == 0) p.addAll(listOf(40L, 200L))
            repeat(d / 5) { p.addAll(listOf(500L, 200L)) }
            repeat(d % 5) { p.addAll(listOf(130L, 200L)) }
            p[p.lastIndex] = 800L
        }
        return p.toLongArray()
    }
}
