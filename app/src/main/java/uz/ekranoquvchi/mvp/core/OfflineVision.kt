package uz.ekranoquvchi.mvp.core

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import uz.ekranoquvchi.mvp.content.ColorNames
import uz.ekranoquvchi.mvp.content.DocGuide
import uz.ekranoquvchi.mvp.content.LabelNames

/**
 * Rasmni telefonning o'zida tahlil qiladi (v45): ML Kit bilan narsalar va yozuv, o'zimiz hisoblagan ranglar, yorug'lik va
 * o'tkirlik. Internet va kalit kerak emas. Hamma metod asosiy oqimdan chaqiriladi; natija ham asosiy oqimda keladi.
 */
object OfflineVision {
    class Result(val labels: List<String>, val colors: List<String>, val light: String?, val text: String?)

    /** Ranglar va yorug'lik. [luma]: 0..255. */
    class Look(val colors: List<String>, val light: String, val luma: Double)

    private const val LOOK_SIDE = 96
    private const val SHARP_SIDE = 480

    private fun scaled(bitmap: Bitmap, side: Int): Bitmap {
        val longSide = maxOf(bitmap.width, bitmap.height)
        if (longSide <= side) return bitmap
        val k = side.toFloat() / longSide
        return Bitmap.createScaledBitmap(
            bitmap, maxOf(2, (bitmap.width * k).toInt()), maxOf(2, (bitmap.height * k).toInt()), true,
        )
    }

    private fun pixels(bitmap: Bitmap): Triple<IntArray, Int, Int> {
        val w = bitmap.width
        val h = bitmap.height
        val px = IntArray(w * h)
        bitmap.getPixels(px, 0, w, 0, 0, w, h)
        return Triple(px, w, h)
    }

    /**
     * Asosiy ranglar va yorug'lik; bo'sh yoki buzuq rasmda null. [center]: faqat o'rtadagi 60% (kiyim, buyum rangi uchun:
     * chetdagi fon aralashmasin).
     */
    fun look(bitmap: Bitmap, center: Boolean = false): Look? = try {
        if (bitmap.width < 2 || bitmap.height < 2) {
            null
        } else {
            val part = if (center && bitmap.width >= 10 && bitmap.height >= 10) {
                Bitmap.createBitmap(
                    bitmap, bitmap.width / 5, bitmap.height / 5, bitmap.width * 3 / 5, bitmap.height * 3 / 5,
                )
            } else {
                bitmap
            }
            val small = scaled(part, LOOK_SIDE)
            val (px, _, _) = pixels(small)
            if (small !== part) small.recycle()
            if (part !== bitmap) part.recycle()
            val luma = ColorNames.meanLuma(px)
            Look(ColorNames.dominant(px, 2), ColorNames.lightWord(luma), luma)
        }
    } catch (_: Throwable) {
        null
    }

    /** O'tkirlik bahosi ([DocGuide.sharpness]); hisoblab bo'lmasa -1. */
    fun sharpness(bitmap: Bitmap): Double = try {
        val small = scaled(bitmap, SHARP_SIDE)
        val (px, w, h) = pixels(small)
        if (small !== bitmap) small.recycle()
        val gray = IntArray(px.size) { i ->
            val c = px[i]
            (((c shr 16) and 0xFF) * 299 + ((c shr 8) and 0xFF) * 587 + (c and 0xFF) * 114) / 1000
        }
        DocGuide.sharpness(gray, w, h)
    } catch (_: Throwable) {
        -1.0
    }

    /** Narsalar (ML Kit, internetsiz model) va, so'ralsa, yozuv. Har qanday xatoda ham [done] chaqiriladi. */
    fun analyze(bitmap: Bitmap, withText: Boolean, done: (Result) -> Unit) {
        val look = look(bitmap)
        var labels: List<String> = emptyList()
        var text: String? = null
        var pending = if (withText) 2 else 1
        fun step() {
            pending--
            if (pending == 0) done(Result(labels, look?.colors ?: emptyList(), look?.light, text))
        }
        labelsOf(bitmap) {
            labels = it
            step()
        }
        if (withText) {
            OcrReader.read(bitmap) {
                text = it
                step()
            }
        }
    }

    private fun labelsOf(bitmap: Bitmap, done: (List<String>) -> Unit) {
        try {
            val labeler = ImageLabeling.getClient(ImageLabelerOptions.Builder().setConfidenceThreshold(0.5f).build())
            labeler.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { list ->
                    done(LabelNames.list(list.map { Pair(it.text, it.confidence) }, 0.5f, 5))
                }
                .addOnFailureListener { done(emptyList()) }
                .addOnCompleteListener { labeler.close() }
        } catch (_: Throwable) {
            done(emptyList())
        }
    }
}
