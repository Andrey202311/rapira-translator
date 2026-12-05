package rapira.lexika;

import com.sun.management.ThreadMXBean;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;

public final class ZamerLeksera {
    private static final int PROGREV = 16;
    private static final int PROGONY = 21;
    private static final ThreadMXBean PAMYAT =
            (ThreadMXBean) ManagementFactory.getThreadMXBean();
    private static volatile Object rezultat;
    private static volatile long kontrolnayaSumma;

    private ZamerLeksera() {
    }

    public static void main(String[] argumenty) throws Exception {
        if (PAMYAT.isThreadAllocatedMemorySupported() && !PAMYAT.isThreadAllocatedMemoryEnabled()) {
            PAMYAT.setThreadAllocatedMemoryEnabled(true);
        }
        Path papka = argumenty.length == 0 ? Path.of("target", "benchmark-input") : Path.of(argumenty[0]);
        Files.createDirectories(papka);
        proverit("repeated", postroitProgrammu(3, 36_000), papka);
        proverit("varied", postroitProgrammu(3_000, 36_000), papka);
    }

    private static String postroitProgrammu(int imen, int stroki) {
        StringBuilder tekst = new StringBuilder("ИМЕНА ");
        for (int i = 0; i < imen; i++) {
            if (i > 0) tekst.append(", ");
            tekst.append('a').append(i);
        }
        tekst.append(";\n");
        for (int i = 0; i < stroki; i++) {
            int imya = i % imen;
            tekst.append('A').append(imya).append(" + 2 -> a").append(imya).append(";\n");
        }
        return tekst.append("КНЦ;\n").toString();
    }

    private static void proverit(String nazvanie, String tekst, Path papka) throws Exception {
        Path fayl = papka.resolve(nazvanie + ".rap");
        Files.writeString(fayl, tekst, StandardCharsets.UTF_8);

        TablicyRazbora etalon = TablicyRazbora.sobrat(new PotokLeksem(tekst));
        if (etalon.oshibka() != null) throw new AssertionError(etalon.oshibka());
        System.out.printf(Locale.ROOT, "input,%s,%d,%d,%d,%d,%d%n", nazvanie,
                Files.size(fayl), etalon.leksemy().size(), etalon.identifikatory().size(),
                otpechatokLeksem(etalon), otpechatokImen(etalon));

        zamer(nazvanie, "read", () -> rezultat = Files.readString(fayl, StandardCharsets.UTF_8));
        zamer(nazvanie, "scan", () -> kontrolnayaSumma = proyti(tekst));
        zamer(nazvanie, "tables", () -> rezultat = TablicyRazbora.sobrat(new PotokLeksem(tekst)));
    }

    private static int otpechatokLeksem(TablicyRazbora tablicy) {
        int summa = 1;
        for (Leksema leksema : tablicy.leksemy()) {
            summa = 31 * summa + otpechatok(leksema);
        }
        return summa;
    }

    private static int otpechatokImen(TablicyRazbora tablicy) {
        int summa = 1;
        for (TablicyRazbora.Imya imya : tablicy.identifikatory()) {
            summa = 31 * summa + otpechatok(imya.pervoe());
            summa = 31 * summa + imya.vhozhdeniya();
        }
        return summa;
    }

    private static int otpechatok(Leksema leksema) {
        int summa = 31 * leksema.vid().ordinal() + leksema.tekst().hashCode();
        summa = 31 * summa + leksema.stroka();
        return 31 * summa + leksema.stolbec();
    }

    private static long proyti(String tekst) throws OshibkaLeksiki {
        PotokLeksem potok = new PotokLeksem(tekst);
        long summa = 0;
        Leksema leksema = potok.sleduyushchaya();
        while (leksema.vid() != VidLeksemy.KONEC_VVODA) {
            summa += leksema.vid().ordinal() + leksema.tekst().length() + leksema.stroka();
            leksema = potok.sleduyushchaya();
        }
        return summa;
    }

    private static void zamer(String vhod, String etap, Operaciya operaciya) throws Exception {
        long[] vremena = new long[PROGONY];
        long[] bayty = new long[PROGONY];
        long potok = Thread.currentThread().getId();
        for (int i = 0; i < PROGREV; i++) operaciya.vypolnit();
        for (int i = 0; i < PROGONY; i++) {
            long p1 = PAMYAT.getThreadAllocatedBytes(potok);
            long t1 = System.nanoTime();
            operaciya.vypolnit();
            vremena[i] = System.nanoTime() - t1;
            long p2 = PAMYAT.getThreadAllocatedBytes(potok);
            bayty[i] = p1 < 0 || p2 < 0 ? -1 : p2 - p1;
        }
        Arrays.sort(vremena);
        Arrays.sort(bayty);
        System.out.printf(Locale.ROOT, "measure,%s,%s,%.3f,%d%n",
                vhod, etap, vremena[PROGONY / 2] / 1_000_000.0, bayty[PROGONY / 2]);
    }

    @FunctionalInterface
    private interface Operaciya {
        void vypolnit() throws Exception;
    }
}
