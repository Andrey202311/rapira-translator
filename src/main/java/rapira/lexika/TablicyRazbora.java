package rapira.lexika;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

record TablicyRazbora(List<Leksema> leksemy, List<Imya> identifikatory, String oshibka) {
    record Imya(Leksema pervoe, int vhozhdeniya) {
    }

    static TablicyRazbora izFayla(Path put) throws IOException {
        return sobrat(PotokLeksem.izFayla(put));
    }

    static TablicyRazbora sobrat(PotokLeksem potok) {
        List<Leksema> leksemy = new ArrayList<>();
        Map<String, Imya> imena = new LinkedHashMap<>();
        String oshibka = null;

        try {
            Leksema leksema = potok.sleduyushchaya();
            while (leksema.vid() != VidLeksemy.KONEC_VVODA) {
                leksemy.add(leksema);
                if (leksema.vid() == VidLeksemy.IDENTIFIKATOR) {
                    Leksema tekushchaya = leksema;
                    String klyuch = tekushchaya.tekst().toLowerCase(Locale.ROOT);
                    // Первое написание и координаты остаются в строке таблицы.
                    imena.compute(klyuch, (k, imya) -> imya == null
                            ? new Imya(tekushchaya, 1)
                            : new Imya(imya.pervoe(), imya.vhozhdeniya() + 1));
                }
                leksema = potok.sleduyushchaya();
            }
        } catch (OshibkaLeksiki e) {
            oshibka = e.getMessage();
        }
        return new TablicyRazbora(leksemy, List.copyOf(imena.values()), oshibka);
    }
}
