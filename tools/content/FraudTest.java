import uz.ekranoquvchi.mvp.content.FraudCheck;

/** javac -d out app/src/main/java/uz/ekranoquvchi/mvp/content/FraudCheck.java tools/content/FraudTest.java && java -cp out FraudTest */
public class FraudTest {
    public static void main(String[] args) {
        String[] warn = {
            "Telefoningizga kelgan SMS kodni menga yuboring", "Kartangiz raqami va parolni ayting",
            "Сообщите код из СМС", "Карта рақамингизни юборинг", "Кодни айтиб беринг", "Send me the code",
            "To'y taklifnomasi.apk", "RASM.APK", "Siz yutdingiz! https://sovga.xyz", "Kartangiz bloklandi: t.me/bank_yordam",
            "Kodni jo‘nating", "Parolingizni tashlang",
        };
        String[] quiet = {
            "Tasdiqlash kodi: 482913. Kodni hech kimga bermang.", "Никому не сообщайте код 1234",
            "Your code is 1234. Do not share this code.", "Ertaga soat 9 da uchrashamiz", "Kodni kiriting: 5566",
            "Rasmni yuboring", "Siz yutdingiz, tabriklaymiz", "Batafsil: https://kun.uz", "apkani chaqiring", "",
        };
        int bad = 0;
        for (String s : warn) if (FraudCheck.warning(s) == null) { bad++; System.out.println("MISSED: " + s); }
        for (String s : quiet) if (FraudCheck.warning(s) != null) { bad++; System.out.println("FALSE: " + s); }
        System.out.println((warn.length + quiet.length - bad) + "/" + (warn.length + quiet.length) + " passed");
        if (bad > 0) System.exit(1);
    }
}
