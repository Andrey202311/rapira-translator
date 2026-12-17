package rapira.sintaksis;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import rapira.lexika.Leksema;
import rapira.lexika.VidLeksemy;

import static rapira.lexika.VidLeksemy.KONEC_VVODA;
import static rapira.sintaksis.LrTablica.NET_PEREHODA;

public final class LrRazbor {
    private static final LrTablica TABLICA = LrTablica.zagruzit();
    private static final List<Produkciya> PRAVILA_GRAMMATIKI = TABLICA.pravila().stream()
            .map(pravilo -> new Produkciya(pravilo.nomer(), pravilo.tekst()))
            .toList();

    public record Produkciya(String nomer, String tekst) {
    }

    public static List<Produkciya> pravilaGrammatiki() {
        return PRAVILA_GRAMMATIKI;
    }

    public enum Deystvie {
        SDVIG("Сдвиг"), SVERTKA("Свёртка"), DOPUSK("Допуск"), OSHIBKA("Ошибка");

        private final String opisanie;

        Deystvie(String opisanie) {
            this.opisanie = opisanie;
        }

        public String opisanie() {
            return opisanie;
        }
    }

    public record Shag(int sostoyanie, Leksema vhod, Deystvie deystvie, int perehod, String pravilo) {
        public String tekstPravila() {
            return pravilo == null ? null : TABLICA.tekstPravila(pravilo);
        }
    }

    public record Oshibka(Leksema naydeno, int sostoyanie, List<VidLeksemy> ozhidalos) {
        public String soobshchenie() {
            String vhod = naydeno.vid() == KONEC_VVODA
                    ? KONEC_VVODA.terminal()
                    : "«" + naydeno.tekst() + "» (" + naydeno.vid().terminal() + ")";
            String varianty = ozhidalos.stream().map(VidLeksemy::terminal).collect(Collectors.joining(", "));
            return "Синтаксическая ошибка: строка " + naydeno.stroka() + ", столбец "
                    + naydeno.stolbec() + ", состояние " + sostoyanie + ". Найдено: " + vhod
                    + ". Ожидалось: " + (varianty.isEmpty() ? "допустимое продолжение" : varianty) + ".";
        }
    }

    public Oshibka razobrat(List<Leksema> leksemy, Leksema konec) {
        return razobrat(leksemy, konec, null);
    }

    public Oshibka razobrat(List<Leksema> leksemy, Leksema konec, Consumer<Shag> trassa) {
        return razobrat(leksemy, konec, trassa, null);
    }

    public record Rezultat(Derevo.Programma programma, Oshibka oshibka) {
    }

    /**
     * Выполняет LR-разбор и собирает дерево по сдвигам и свёрткам.
     *
     * @param leksemy лексемы исходной программы без признака конца ввода
     * @param konec признак конца ввода с координатами конца исходника
     * @return дерево при допуске или сведения о первой синтаксической ошибке
     */
    public Rezultat postroitDerevo(List<Leksema> leksemy, Leksema konec) {
        SborshchikDereva derevo = new SborshchikDereva();
        Oshibka oshibka = razobrat(leksemy, konec, null, derevo);
        return new Rezultat(oshibka == null ? derevo.programma() : null, oshibka);
    }

    private Oshibka razobrat(List<Leksema> leksemy, Leksema konec, Consumer<Shag> trassa,
                            SborshchikDereva derevo) {
        int[] stek = new int[32];
        int vershina = 0;
        int poziciya = 0;
        while (true) {
            Leksema vhod = poziciya < leksemy.size() ? leksemy.get(poziciya) : konec;
            int sostoyanie = stek[vershina];
            int cel = TABLICA.sdvig(sostoyanie, vhod.vid());
            if (cel != NET_PEREHODA) {
                if (derevo != null) {
                    derevo.sdvig(vhod);
                }
                if (trassa != null) {
                    trassa.accept(new Shag(sostoyanie, vhod, Deystvie.SDVIG, cel, null));
                }
                poziciya++;
            } else {
                LrTablica.Pravilo pravilo = TABLICA.svertka(sostoyanie, vhod.vid());
                if (pravilo == null) {
                    return oshibka(vhod, sostoyanie, ozhidaemye(stek, vershina), trassa);
                }
                if (derevo != null) {
                    derevo.svertka(pravilo);
                }
                // После снятия правой части переход ищется из открывшегося состояния.
                // Текущая лексема остаётся на входе до следующего сдвига.
                vershina -= pravilo.dlina();
                int predydushchee = stek[vershina];
                if (TABLICA.dopusk(predydushchee, pravilo)) {
                    if (trassa != null) {
                        trassa.accept(new Shag(sostoyanie, vhod, Deystvie.SVERTKA, 0, pravilo.nomer()));
                    }
                    if (vhod.vid() != KONEC_VVODA) {
                        return oshibka(vhod, 0, List.of(KONEC_VVODA), trassa);
                    }
                    if (trassa != null) {
                        trassa.accept(new Shag(0, vhod, Deystvie.DOPUSK, NET_PEREHODA, null));
                    }
                    return null;
                }
                cel = TABLICA.perehod(predydushchee, pravilo);
                if (cel == NET_PEREHODA) {
                    throw new IllegalStateException("Нет перехода после правила " + pravilo.nomer());
                }
                if (trassa != null) {
                    trassa.accept(new Shag(sostoyanie, vhod, Deystvie.SVERTKA, cel, pravilo.nomer()));
                }
            }
            if (++vershina == stek.length) {
                stek = Arrays.copyOf(stek, stek.length * 2);
            }
            stek[vershina] = cel;
        }
    }

    private static Oshibka oshibka(Leksema vhod, int sostoyanie, List<VidLeksemy> ozhidalos, Consumer<Shag> trassa) {
        if (trassa != null) {
            trassa.accept(new Shag(sostoyanie, vhod, Deystvie.OSHIBKA, NET_PEREHODA, null));
        }
        return new Oshibka(vhod, sostoyanie, ozhidalos);
    }

    private static List<VidLeksemy> ozhidaemye(int[] stek, int vershina) {
        List<VidLeksemy> varianty = new ArrayList<>();
        int[] proba = new int[vershina + 2];
        for (VidLeksemy vid : VidLeksemy.values()) {
            System.arraycopy(stek, 0, proba, 0, vershina + 1);
            if (mozhnoProchitat(proba, vershina, vid)) {
                varianty.add(vid);
            }
        }
        return List.copyOf(varianty);
    }

    // Для диагностики проверяем свёртки на копии стека без чтения входа.
    private static boolean mozhnoProchitat(int[] stek, int vershina, VidLeksemy vid) {
        while (true) {
            int sostoyanie = stek[vershina];
            if (TABLICA.sdvig(sostoyanie, vid) != NET_PEREHODA) {
                return true;
            }
            LrTablica.Pravilo pravilo = TABLICA.svertka(sostoyanie, vid);
            if (pravilo == null || pravilo.dlina() > vershina) {
                return false;
            }
            vershina -= pravilo.dlina();
            if (TABLICA.dopusk(stek[vershina], pravilo)) {
                return vid == KONEC_VVODA;
            }
            int cel = TABLICA.perehod(stek[vershina], pravilo);
            if (cel == NET_PEREHODA) {
                return false;
            }
            stek[++vershina] = cel;
        }
    }
}
