package uz.ekranoquvchi.mvp.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.text.DateFormat
import java.util.Date
import uz.ekranoquvchi.mvp.content.AiRoute
import uz.ekranoquvchi.mvp.net.AiClient
import uz.ekranoquvchi.mvp.net.AiKeys
import uz.ekranoquvchi.mvp.util.Prefs

/**
 * Sun'iy intellekt yoki qurilmadagi usul tanlovi (v45). Foydalanuvchi tanlovi ([Prefs.aiSource]) va hozirgi vaziyat
 * (onlayn yoqilganmi, kalit bormi, internet bormi, kalit limiti tugaganmi) [AiRoute] ga beriladi; yo'nalishni o'sha hal qiladi.
 * Hech qachon tarmoqqa chiqmaydi.
 */
object SmartDescribe {
    fun situation(c: Context): AiRoute.Situation {
        val now = System.currentTimeMillis()
        return AiRoute.Situation(
            onlineOn = Prefs.onlineEnabled(c),
            hasKey = AiClient.activeProvider(c) != null,
            networkUp = networkUp(c),
            limitUntilMs = AiClient.limitUntilMs(c),
            nowMs = now,
        )
    }

    fun plan(c: Context): AiRoute.Plan = AiRoute.plan(Prefs.aiSource(c), situation(c))

    /** Qurilmada internet bormi (tizim ma'lumoti). Aniqlab bo'lmasa bor deb hisoblanadi: so'rovning o'zi xato beradi. */
    fun networkUp(c: Context): Boolean = try {
        val cm = c.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork
        val caps = if (net == null) null else cm.getNetworkCapabilities(net)
        caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (_: Throwable) {
        true
    }

    /** Limit tiklanadigan vaqt ("14:30"); noma'lum bo'lsa null. */
    fun untilText(ms: Long): String? =
        if (ms <= 0L) null else DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(ms))

    private fun providerName(p: AiClient.Provider): String = when (p) {
        AiClient.Provider.CLAUDE -> "Claude"
        AiClient.Provider.GEMINI -> "Gemini"
        AiClient.Provider.OPENAI -> "ChatGPT"
        AiClient.Provider.XAI -> "Grok"
        AiClient.Provider.CUSTOM -> "Boshqa xizmat"
    }

    /** «Sun'iy intellekt holati» e'loni: tanlov, kalitlar va hozir nima ishlashi. */
    fun statusText(c: Context): String {
        val provider = AiClient.activeProvider(c)
        val keyCount = if (provider == null) 0 else AiKeys.count(c, provider.vaultId)
        val s = situation(c)
        return AiRoute.statusText(
            Prefs.aiSource(c), s, provider?.let { providerName(it) }, keyCount, untilText(s.limitUntilMs),
        )
    }
}
