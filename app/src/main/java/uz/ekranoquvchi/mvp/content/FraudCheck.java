package uz.ekranoquvchi.mvp.content;

import java.util.Locale;
import java.util.regex.Pattern;

/** Bildirishnomadagi firibgarlik belgilari. Faqat ogohlantiradi: belgi topilmasa ham xabar xavfsiz degani emas. */
public final class FraudCheck {
    private static final Pattern APK = Pattern.compile("\\.(apk|apks|xapk)(?![\\p{L}\\p{N}])");
    // "bermang", "aytmang", "не сообщайте" kabi inkor shakllari bu ro'yxatga mos kelmaydi
    private static final Pattern ASK = Pattern.compile("(?<!\\p{L})(yuboring|yuborib|jo'nating|ayting|aytib|bering|tashlang"
            + "|юборинг|юбориб|жўнатинг|айтинг|айтиб|беринг|ташланг"
            + "|отправьте|сообщите|пришлите|скажите|назовите|продиктуйте|скиньте|send|share|reply with)(?!\\p{L})");
    private static final Pattern ENGLISH_NOT = Pattern.compile("(?<!\\p{L})(do not|don't|never|not to) (send|share|reply with)");
    private static final Pattern SECRET = Pattern.compile("(?<!\\p{L})("
            + "(sms[- ]?)?kod(i|ni|ini|ingiz|ingizni)?|parol(i|ni|ini|ingiz|ingizni)?|pin[- ]?kod\\p{L}*|cvv2?"
            + "|karta(ngiz|ning|ngizning)?\\s+(raqam\\p{L}*|ma'lumot\\p{L}*)"
            + "|код(и|ни|ини|ингиз|ингизни)?|парол(ь|и|ни|ини|ингиз|ингизни)?|номер карты|данные карты|карта(нгиз)?\\s+рақам\\p{L}*"
            + "|code|password|card number)(?!\\p{L})");
    private static final Pattern LINK = Pattern.compile("https?://|www\\.|t\\.me/|bit\\.ly/"
            + "|(?<![@\\p{L}\\p{N}])[a-z0-9-]+\\.(com|ru|uz|net|xyz|top|click|link|info|site|online)(?![a-z0-9])");
    private static final Pattern BAIT = Pattern.compile("yutdingiz|yutib oldingiz|yutuq|sovg'a|mukofot|bloklandi|bloklanadi"
            + "|moddiy yordam|kompensatsiya|ютдингиз|ютуқ|совға|мукофот|блокланди|моддий ёрдам|выиграли|приз|заблокир|компенсац"
            + "|you won|winner|prize|blocked|suspended");

    private FraudCheck() {
    }

    /** Ogohlantirish matni yoki belgi topilmasa null. */
    public static String warning(String text) {
        if (text == null) return null;
        String t = text.toLowerCase(Locale.ROOT).replaceAll("[‘’ʻʼ`´]", "'");
        if (APK.matcher(t).find()) {
            return "Diqqat! Xabarda APK fayl bor. Uni o'rnatmang: firibgarlik bo'lishi mumkin.";
        }
        if (SECRET.matcher(t).find() && ASK.matcher(ENGLISH_NOT.matcher(t).replaceAll("")).find()) {
            return "Diqqat! Kod, parol yoki karta ma'lumoti so'ralayotganga o'xshaydi. Hech kimga bermang.";
        }
        if (LINK.matcher(t).find() && BAIT.matcher(t).find()) {
            return "Diqqat! Shubhali havola bo'lishi mumkin. Ochishdan oldin tekshiring.";
        }
        return null;
    }
}
