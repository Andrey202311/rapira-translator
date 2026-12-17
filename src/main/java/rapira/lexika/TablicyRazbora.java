package rapira.lexika;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public record TablicyRazbora(List<Leksema> leksemy, List<Imya> identifikatory,
                     List<Konstanta> konstanty, Leksema konecVvoda, OshibkaLeksiki oshibka) {
    public record Imya(Leksema pervoe, int vhozhdeniya) {
    }

    public record Konstanta(int znachenie, Leksema pervaya, int vhozhdeniya) {
    }

    private static final class Schetchik {
        private final Leksema pervoe;
        private int vhozhdeniya = 1;

        private Schetchik(Leksema pervoe) {
            this.pervoe = pervoe;
        }
    }

    /**
     * Собирает поток лексем и таблицы имён и констант.
     * При ошибке сохраняет элементы, прочитанные до неё.
     */
    public static TablicyRazbora sobrat(PotokLeksem potok) {
        List<Leksema> leksemy = new ArrayList<>();
        Map<String, Schetchik> imena = new LinkedHashMap<>();
        Map<Integer, Schetchik> chisla = new LinkedHashMap<>();
        OshibkaLeksiki oshibka = null;
        Leksema konecVvoda = null;

        try {
            Leksema leksema = potok.sleduyushchaya();
            while (leksema.vid() != VidLeksemy.KONEC_VVODA) {
                leksemy.add(leksema);
                if (leksema.vid() == VidLeksemy.IDENTIFIKATOR) {
                    String klyuch = leksema.tekst().toLowerCase(Locale.ROOT);
                    uchest(imena, klyuch, leksema);
                } else if (leksema.vid() == VidLeksemy.KONSTANTA) {
                    uchest(chisla, Integer.parseInt(leksema.tekst()), leksema);
                }
                leksema = potok.sleduyushchaya();
            }
            konecVvoda = leksema;
        } catch (OshibkaLeksiki e) {
            oshibka = e;
        }

        // Счётчики нужны только при разборе. В таблицу идут готовые неизменяемые записи.
        List<Imya> identifikatory = new ArrayList<>(imena.size());
        for (Schetchik schetchik : imena.values()) {
            identifikatory.add(new Imya(schetchik.pervoe, schetchik.vhozhdeniya));
        }
        List<Konstanta> konstanty = new ArrayList<>(chisla.size());
        for (var zapis : chisla.entrySet()) {
            Schetchik schetchik = zapis.getValue();
            konstanty.add(new Konstanta(zapis.getKey(), schetchik.pervoe, schetchik.vhozhdeniya));
        }
        return new TablicyRazbora(Collections.unmodifiableList(leksemy), List.copyOf(identifikatory), List.copyOf(konstanty), konecVvoda, oshibka);
    }

    private static <K> void uchest(Map<K, Schetchik> zapis, K klyuch, Leksema leksema) {
        Schetchik schetchik = zapis.get(klyuch);
        if (schetchik == null) {
            zapis.put(klyuch, new Schetchik(leksema));
        } else {
            schetchik.vhozhdeniya++;
        }
    }
}
