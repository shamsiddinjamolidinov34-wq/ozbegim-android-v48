package uz.ekranoquvchi.mvp.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Bundle
import android.util.Base64
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import uz.ekranoquvchi.mvp.content.AiRoute
import uz.ekranoquvchi.mvp.content.DocGuide
import uz.ekranoquvchi.mvp.content.MedicineText
import uz.ekranoquvchi.mvp.content.MeterText
import uz.ekranoquvchi.mvp.content.ScreenSummaryText
import uz.ekranoquvchi.mvp.core.OcrReader
import uz.ekranoquvchi.mvp.core.OfflineVision
import uz.ekranoquvchi.mvp.core.SmartDescribe
import uz.ekranoquvchi.mvp.net.AiClient
import uz.ekranoquvchi.mvp.net.Online
import uz.ekranoquvchi.mvp.util.Prefs
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Calendar
import java.util.Locale

/**
 * Kamera bilan o'qish (v45: rejimlar bilan). Yozuv, hujjat, dori yorlig'i, hisoblagich va rang telefonning o'zida
 * (internetsiz) tahlil qilinadi. Surat faqat «Atrofni tasvirlash» bosilganda va "Sun'iy intellekt manbasi" sozlamasi ruxsat
 * bersagina internetga yuboriladi; internet, kalit yoki limit bo'lmasa, tasvirlash ham telefonning o'zida bajariladi.
 */
class CameraReadActivity : AppCompatActivity() {
    private enum class Mode(val key: String, val title: String, val hint: String) {
        GENERAL("general", "Oddiy o'qish", "Yozuvni o'qiydi."),
        DOCUMENT("document", "Hujjat", "Qog'oz to'liq tushganini, yorug'lik va o'tkirlikni tekshirib o'qiydi."),
        MEDICINE("medicine", "Dori yorlig'i", "Yaroqlilik muddati va dozani ajratib aytadi."),
        METER("meter", "Hisoblagich", "Ko'rsatkich raqamlarini bittalab aytadi."),
        COLOR("color", "Rang va yorug'lik", "Buyum yoki kiyim rangi va yorug'likni aytadi.");

        companion object {
            fun of(key: String?): Mode = values().firstOrNull { it.key == key } ?: GENERAL
        }
    }

    private lateinit var output: TextView
    private lateinit var shootButton: Button
    private val file by lazy { File(File(cacheDir, "shared").apply { mkdirs() }, "camera.jpg") }
    private val store by lazy { getSharedPreferences("camera_read", MODE_PRIVATE) }
    private var busy = false
    private var mode = Mode.GENERAL

    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) shoot() else show("Kameraga ruxsat berilmadi. Telefon sozlamalaridan O'zbegimga kamera ruxsatini bering.")
    }
    private val camera = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) processPhoto() else show("Surat olinmadi.")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "Kamera bilan o'qish"
        mode = Mode.of(intent?.getStringExtra("mode") ?: try { store.getString("mode", null) } catch (_: Throwable) { null })
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(48, 32, 48, 32)
        fun button(label: String, action: () -> Unit): Button {
            val b = Button(this)
            b.text = label
            b.setOnClickListener { action() }
            box.addView(b)
            return b
        }
        shootButton = button("") { start() }
        for (m in Mode.values()) {
            val b = button("${m.title} rejimi") {
                setMode(m)
                start()
            }
            b.contentDescription = "${m.title} rejimi. ${m.hint}"
        }
        button("Atrofni tasvirlash (sun'iy intellekt yoki telefonda)") { describe() }
        button("Yopish") { finish() }
        output = TextView(this)
        output.textSize = 20f
        output.isFocusable = true
        output.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        box.addView(output)
        val scroll = ScrollView(this)
        scroll.addView(box)
        setContentView(scroll)
        refreshShootLabel()
        if (savedInstanceState == null) {
            file.delete()
            start()
        }
    }

    override fun onDestroy() {
        // Surat (hujjat, dori va h.k.) telefonda saqlanib qolmaydi
        if (isFinishing) file.delete()
        super.onDestroy()
    }

    private fun show(text: String) {
        output.text = text
    }

    private fun setMode(m: Mode) {
        mode = m
        try {
            store.edit().putString("mode", m.key).apply()
        } catch (_: Throwable) {
        }
        refreshShootLabel()
    }

    private fun refreshShootLabel() {
        shootButton.text = "Suratga olish: ${mode.title}"
        shootButton.contentDescription = "Suratga olish. Hozirgi rejim: ${mode.title}. ${mode.hint}"
    }

    private fun start() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            shoot()
        } else {
            permission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun shoot() {
        try {
            camera.launch(FileProvider.getUriForFile(this, "$packageName.files", file))
        } catch (_: Exception) {
            show("Kamera ilovasi ochilmadi.")
        }
    }

    /** ImageDecoder suratning burilishini (EXIF) o'zi to'g'rilaydi. */
    private fun photo(): Bitmap? = try {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetSampleSize(maxOf(1, (maxOf(info.size.width, info.size.height) + 2047) / 2048))
        }
    } catch (_: Throwable) {
        null
    }

    // ------------------------------------------------------------------ rejimlar

    private fun processPhoto() {
        val bitmap = photo() ?: return show("Suratni ochib bo'lmadi.")
        when (mode) {
            Mode.GENERAL -> readGeneral(bitmap)
            Mode.DOCUMENT -> readDocument(bitmap)
            Mode.MEDICINE -> readMedicine(bitmap)
            Mode.METER -> readMeter(bitmap)
            Mode.COLOR -> readColor(bitmap)
        }
    }

    private fun readGeneral(bitmap: Bitmap) {
        show("Yozuv o'qilmoqda")
        OcrReader.read(bitmap) { text ->
            if (isDestroyed) return@read
            show(
                when {
                    text == null -> "Yozuvni tanib bo'lmadi. Atrofni tasvirlash tugmasini sinang."
                    text.isEmpty() -> "Lotin yozuvi topilmadi. Qayta suratga oling yoki tasvirlash tugmasini bosing. " +
                        "Kirill yozuvi internetsiz tanilmaydi."
                    else -> text
                }
            )
        }
    }

    /** Hujjat: avval qog'oz, yorug'lik va o'tkirlik tekshiriladi (maslahat), keyin topilgan matn o'qiladi. */
    private fun readDocument(bitmap: Bitmap) {
        show("Hujjat tekshirilmoqda va o'qilmoqda")
        val look = OfflineVision.look(bitmap)
        val sharp = OfflineVision.sharpness(bitmap)
        OcrReader.readLines(bitmap) { r ->
            if (isDestroyed) return@readLines
            val report = DocGuide.check(bitmap.width, bitmap.height, r?.boxes ?: emptyList(), look?.luma ?: 128.0, sharp)
            val text = r?.text.orEmpty()
            val sb = StringBuilder(DocGuide.adviceText(report))
            if (!report.ok) sb.append(" Yaxshiroq natija uchun qayta suratga oling.")
            if (text.isNotEmpty()) sb.append(" Matn: ").append(text)
            show(sb.toString())
        }
    }

    private fun readMedicine(bitmap: Bitmap) {
        show("Dori yorlig'i o'qilmoqda")
        OcrReader.read(bitmap) { text ->
            if (isDestroyed) return@read
            val cal = Calendar.getInstance()
            show(MedicineText.speech(text.orEmpty(), cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH)))
        }
    }

    private fun readMeter(bitmap: Bitmap) {
        show("Hisoblagich o'qilmoqda")
        OcrReader.read(bitmap) { text ->
            if (isDestroyed) return@read
            show(MeterText.summary(text.orEmpty()))
        }
    }

    private fun readColor(bitmap: Bitmap) {
        val look = OfflineVision.look(bitmap, center = true)
        show(
            if (look == null) {
                "Suratdan rang aniqlanmadi. Qayta suratga oling."
            } else {
                val colors = if (look.colors.isEmpty()) "aniqlanmadi" else look.colors.joinToString(", ")
                "Yorug'lik: ${look.light}. Asosiy ranglar: $colors. Buyumni suratning o'rtasiga qo'ying: chetdagi fon hisobga olinmaydi."
            }
        )
    }

    // ------------------------------------------------------------------ tasvirlash (sun'iy intellekt yoki qurilmada)

    private fun describe() {
        if (busy) return
        val bitmap = photo() ?: return show("Avval suratga oling.")
        val plan = SmartDescribe.plan(this)
        when (plan.way) {
            AiRoute.Way.BLOCKED -> show(AiRoute.blockedSpeech(plan.reason, SmartDescribe.untilText(plan.limitUntilMs)))
            AiRoute.Way.DEVICE -> deviceDescribe(
                bitmap,
                if (plan.reason == AiRoute.Reason.USER_DEVICE || plan.reason == AiRoute.Reason.NONE) {
                    ""
                } else {
                    AiRoute.reasonText(plan.reason, SmartDescribe.untilText(plan.limitUntilMs))
                }
            )
            AiRoute.Way.AI -> aiDescribe(bitmap)
        }
    }

    private fun aiDescribe(bitmap: Bitmap) {
        busy = true
        show("Tasvirlanmoqda")
        val app = applicationContext
        val lang = if (Prefs.isUzbekText(app)) "uz" else Locale.getDefault().language
        Online.async({
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            AiClient.describePhoto(app, Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP), lang)
        }) { answer ->
            if (isDestroyed) {
                busy = false
                return@async
            }
            if (answer.isNullOrBlank() && Prefs.aiSource(app) == AiRoute.Mode.AUTO) {
                // Internet yoki kalit ishlamadi: avtomatik rejimda tasvirlash telefonning o'zida davom etadi
                val f = AiClient.lastFailureInfo()
                deviceDescribe(bitmap, AiRoute.reasonText(f.reason, SmartDescribe.untilText(f.untilMs)))
            } else {
                busy = false
                show(answer ?: AiClient.problemMessage(app) ?: "Tasvirlab bo'lmadi. Internetni tekshiring.")
            }
        }
    }

    private fun deviceDescribe(bitmap: Bitmap, intro: String) {
        busy = true
        show("Telefonda tasvirlanmoqda")
        OfflineVision.analyze(bitmap, true) { r ->
            busy = false
            if (isDestroyed) return@analyze
            val text = ScreenSummaryText.image(r.labels, r.colors, r.light, r.text)
            show(if (intro.isBlank()) text else "$intro $text")
        }
    }
}
