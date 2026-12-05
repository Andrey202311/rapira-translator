package rapira.sintaksis;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import rapira.lexika.VidLeksemy;

final class LrTablica {
    private static final int CHISLO_SOSTOYANIY = 56;
    static final int NET_PEREHODA = -1;
    private static final int CHISLO_TERMINALOV = VidLeksemy.values().length;
    private final int[][] sdvigi = new int[CHISLO_SOSTOYANIY][CHISLO_TERMINALOV];
    private final int[][] perehody;
    private final Pravilo[][] svertki = new Pravilo[CHISLO_SOSTOYANIY][CHISLO_TERMINALOV];
    private final Map<String, Pravilo> pravila;
    private int dopusk = NET_PEREHODA;

    record Pravilo(String nomer, String tekst, int neterminal, int dlina) {
    }

    private LrTablica(int neterminaly, Map<String, Pravilo> pravila) {
        this.pravila = Collections.unmodifiableMap(new LinkedHashMap<>(pravila));
        perehody = new int[CHISLO_SOSTOYANIY][neterminaly];
        for (int sostoyanie = 0; sostoyanie < CHISLO_SOSTOYANIY; sostoyanie++) {
            Arrays.fill(sdvigi[sostoyanie], NET_PEREHODA);
            Arrays.fill(perehody[sostoyanie], NET_PEREHODA);
        }
    }

    static LrTablica zagruzit() {
        Map<String, Integer> neterminaly = new LinkedHashMap<>();
        Map<String, Pravilo> pravila = prochitatPravila(neterminaly);
        LrTablica tablica = new LrTablica(neterminaly.size(), pravila);
        Map<String, VidLeksemy> terminaly = new LinkedHashMap<>();
        for (VidLeksemy vid : VidLeksemy.values()) {
            terminaly.put(vid.terminal(), vid);
        }

        String[] usloviyaSdviga = new String[CHISLO_SOSTOYANIY];
        try (BufferedReader chitatel = otkryt("lr.tsv")) {
            int nomerStroki = 0;
            for (String stroka; (stroka = chitatel.readLine()) != null; ) {
                nomerStroki++;
                try {
                    tablica.prochitatDeystvie(stroka, neterminaly, terminaly, usloviyaSdviga);
                } catch (IllegalArgumentException e) {
                    throw new IllegalStateException("lr.tsv, строка " + nomerStroki + ": " + e.getMessage(), e);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Ошибка чтения решающей LR-таблицы", e);
        }
        if (tablica.dopusk == NET_PEREHODA) {
            throw new IllegalStateException("В lr.tsv отсутствует действие допуска.");
        }
        tablica.proveritSdvigi(usloviyaSdviga);
        return tablica;
    }

    private void prochitatDeystvie(String stroka, Map<String, Integer> neterminaly,
                                   Map<String, VidLeksemy> terminaly, String[] usloviyaSdviga) {
        String[] polya = stroka.split("\\t", -1);
        if (polya.length != 4) {
            throw new IllegalArgumentException("ожидались четыре поля");
        }
        int sostoyanie = nomerSostoyaniya(polya[0]);
        String simvol = polya[2];
        switch (polya[1]) {
            case "A" -> {
                if (sostoyanie != 0 || dopusk != NET_PEREHODA) {
                    throw new IllegalArgumentException("ожидался один допуск в состоянии 0");
                }
                dopusk = nayti(neterminaly, simvol);
            }
            case "G" -> {
                int cel = nomerSostoyaniya(polya[3]);
                Integer neterminal = neterminaly.get(simvol);
                int[] perehodyStroki = neterminal == null ? sdvigi[sostoyanie] : perehody[sostoyanie];
                int kolonka = neterminal == null ? nayti(terminaly, simvol).ordinal() : neterminal;
                if (perehodyStroki[kolonka] != NET_PEREHODA) {
                    throw new IllegalArgumentException("повторный переход по символу " + simvol);
                }
                perehodyStroki[kolonka] = cel;
            }
            case "R" -> {
                Pravilo pravilo = nayti(pravila, polya[3]);
                if ("*default*".equals(simvol)) {
                    for (int i = 0; i < CHISLO_TERMINALOV; i++) {
                        zapisatSvertku(sostoyanie, i, pravilo);
                    }
                } else {
                    for (String vhod : simvol.split(" ")) {
                        zapisatSvertku(sostoyanie, nayti(terminaly, vhod).ordinal(), pravilo);
                    }
                }
            }
            case "S" -> {
                if (usloviyaSdviga[sostoyanie] != null) {
                    throw new IllegalArgumentException("повторная строка сдвига");
                }
                usloviyaSdviga[sostoyanie] = simvol;
            }
            default -> throw new IllegalArgumentException("неизвестное действие «" + polya[1] + "»");
        }
    }

    private void zapisatSvertku(int sostoyanie, int terminal, Pravilo pravilo) {
        if (svertki[sostoyanie][terminal] != null) {
            throw new IllegalArgumentException("повторная свёртка для одного терминала");
        }
        svertki[sostoyanie][terminal] = pravilo;
    }

    private static int nomerSostoyaniya(String pole) {
        int nomer = Integer.parseInt(pole);
        if (nomer < 0 || nomer >= CHISLO_SOSTOYANIY) {
            throw new IllegalArgumentException("неизвестное состояние " + nomer);
        }
        return nomer;
    }

    private static <T> T nayti(Map<String, T> znacheniya, String imya) {
        T znachenie = znacheniya.get(imya);
        if (znachenie == null) {
            throw new IllegalArgumentException("неизвестный символ или правило «" + imya + "»");
        }
        return znachenie;
    }

    private void proveritSdvigi(String[] usloviya) {
        for (int sostoyanie = 0; sostoyanie < CHISLO_SOSTOYANIY; sostoyanie++) {
            String uslovie = usloviya[sostoyanie];
            var yavnyySdvig = uslovie == null || uslovie.isEmpty()
                    ? List.<String>of() : Arrays.asList(uslovie.split(" "));
            int sdvigov = 0;
            for (VidLeksemy vid : VidLeksemy.values()) {
                boolean estSdvig = sdvig(sostoyanie, vid) != NET_PEREHODA;
                if (estSdvig) {
                    sdvigov++;
                }
                if ((!yavnyySdvig.isEmpty() && estSdvig != yavnyySdvig.contains(vid.terminal()))
                        || (estSdvig && svertka(sostoyanie, vid) != null)) {
                    throw new IllegalStateException("Действия расходятся в состоянии " + sostoyanie);
                }
            }
            if ((uslovie != null) != (sdvigov != 0)) {
                throw new IllegalStateException("Строка сдвига без перехода или переход без сдвига: " + sostoyanie);
            }
        }
    }

    private static Map<String, Pravilo> prochitatPravila(Map<String, Integer> neterminaly) {
        Map<String, Pravilo> pravila = new LinkedHashMap<>();
        try (BufferedReader chitatel = otkryt("pravila.tsv")) {
            for (String stroka; (stroka = chitatel.readLine()) != null; ) {
                String[] polya = stroka.split("\\t", 2);
                String[] storony = polya.length == 2 ? polya[1].split(" ::= ", 2) : new String[0];
                if (storony.length != 2 || polya[0].isBlank() || storony[0].isBlank() || storony[1].isBlank()) {
                    throw new IllegalStateException("Некорректная запись в pravila.tsv: " + stroka);
                }
                int sleva = neterminaly.computeIfAbsent(storony[0], klyuch -> neterminaly.size());
                int dlina = "ε".equals(storony[1]) ? 0 : storony[1].split(" ").length;
                if (pravila.putIfAbsent(polya[0], new Pravilo(polya[0], polya[1], sleva, dlina)) != null) {
                    throw new IllegalStateException("Повтор правила " + polya[0] + " в pravila.tsv");
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Ошибка чтения правил грамматики", e);
        }
        return pravila;
    }

    private static BufferedReader otkryt(String imya) throws IOException {
        var potok = LrTablica.class.getResourceAsStream(imya);
        if (potok == null) {
            throw new IOException("Отсутствует " + imya);
        }
        return new BufferedReader(new InputStreamReader(potok, StandardCharsets.UTF_8));
    }

    int sdvig(int sostoyanie, VidLeksemy vid) {
        return sdvigi[sostoyanie][vid.ordinal()];
    }

    int perehod(int sostoyanie, Pravilo pravilo) {
        return perehody[sostoyanie][pravilo.neterminal()];
    }

    Pravilo svertka(int sostoyanie, VidLeksemy vid) {
        return svertki[sostoyanie][vid.ordinal()];
    }

    String tekstPravila(String nomer) {
        return pravila.get(nomer).tekst();
    }

    Collection<Pravilo> pravila() {
        return pravila.values();
    }

    boolean dopusk(int sostoyanie, Pravilo pravilo) {
        return sostoyanie == 0 && pravilo.neterminal() == dopusk;
    }
}
