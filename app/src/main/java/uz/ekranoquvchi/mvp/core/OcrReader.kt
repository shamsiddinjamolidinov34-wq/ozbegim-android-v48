package uz.ekranoquvchi.mvp.core

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import uz.ekranoquvchi.mvp.content.DocGuide

/** Rasmdagi lotin yozuvini telefonning o'zida o'qiydi (internet va kalit kerak emas). Kirill yozuvi tanilmaydi. */
object OcrReader {
    /** onResult asosiy oqimda chaqiriladi: null - tanib bo'lmadi (xato), bo'sh - yozuv topilmadi. */
    fun read(bitmap: Bitmap, onResult: (String?) -> Unit) {
        try {
            val client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            client.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { onResult(it.text.trim()) }
                .addOnFailureListener { onResult(null) }
                .addOnCompleteListener { client.close() }
        } catch (_: Throwable) {
            // Masalan, qulf ochilmasdan oldin ML Kit hali ishga tushmagan bo'ladi
            onResult(null)
        }
    }

    /** Yozuv va har qatorning qutisi (hujjat yo'riqchisi uchun). */
    class Lines(val text: String, val boxes: List<DocGuide.Box>)

    /** onResult asosiy oqimda chaqiriladi: null - tanib bo'lmadi (xato). */
    fun readLines(bitmap: Bitmap, onResult: (Lines?) -> Unit) {
        try {
            val client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            client.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { t ->
                    val boxes = ArrayList<DocGuide.Box>()
                    for (block in t.textBlocks) {
                        for (line in block.lines) {
                            val r = line.boundingBox ?: continue
                            boxes.add(DocGuide.Box(r.left, r.top, r.right, r.bottom))
                        }
                    }
                    onResult(Lines(t.text.trim(), boxes))
                }
                .addOnFailureListener { onResult(null) }
                .addOnCompleteListener { client.close() }
        } catch (_: Throwable) {
            onResult(null)
        }
    }
}
