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
            for (String stroka; (stroka = chitatel.readLine()) != null; ) {
                String[] polya = stroka.split("\\t", -1);
                int sostoyanie = Integer.parseInt(polya[0]);
                String simvol = polya[2];
                switch (polya[1]) {
                    case "A" -> tablica.dopusk = neterminaly.get(simvol);
                    case "G" -> {
                        int cel = Integer.parseInt(polya[3]);
                        if (neterminaly.containsKey(simvol)) {
                            tablica.perehody[sostoyanie][neterminaly.get(simvol)] = cel;
                        } else {
                            tablica.sdvigi[sostoyanie][terminaly.get(simvol).ordinal()] = cel;
                        }
                    }
                    case "R" -> {
                        Pravilo pravilo = pravila.get(polya[3]);
                        if ("*default*".equals(simvol)) {
                            Arrays.fill(tablica.svertki[sostoyanie], pravilo);
                        } else {
                            for (String vhod : simvol.split(" ")) {
                                tablica.svertki[sostoyanie][terminaly.get(vhod).ordinal()] = pravilo;
                            }
                        }
                    }
                    case "S" -> usloviyaSdviga[sostoyanie] = simvol;
                    default -> throw new IllegalStateException("Неизвестная строка LR-таблицы: " + stroka);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Ошибка чтения решающей LR-таблицы", e);
        }
        tablica.proveritSdvigi(usloviyaSdviga);
        return tablica;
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
                String[] storony = polya[1].split(" ::= ", 2);
                int sleva = neterminaly.computeIfAbsent(storony[0], klyuch -> neterminaly.size());
                int dlina = "ε".equals(storony[1]) ? 0 : storony[1].split(" ").length;
                pravila.put(polya[0], new Pravilo(polya[0], polya[1], sleva, dlina));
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
