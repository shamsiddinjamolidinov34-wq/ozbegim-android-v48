package javax.sound.sampled;

/**
 * Faqat NOT_SPECIFIED doimiysi kerak (jump3r uchun qolip). Android'da javax.sound yo'q; sababi va R8 haqidagi eslatma
 * {@link AudioFormat} sinfida.
 */
public class AudioSystem {
    public static final int NOT_SPECIFIED = -1;

    private AudioSystem() {
    }
}
