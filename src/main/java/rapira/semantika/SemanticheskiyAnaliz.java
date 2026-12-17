package rapira.semantika;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import rapira.lexika.Leksema;
import rapira.sintaksis.Derevo;

public final class SemanticheskiyAnaliz {
    public record Oshibka(String deystvie, Leksema mesto, String soobshchenie) {
    }

    /**
     * Проверяет объявления, употребления имён и метки вариантов ВЫБОР.
     *
     * @param programma дерево, полученное после успешного синтаксического разбора
     * @return первая обнаруженная ошибка или {@code null}, если проверка пройдена
     */
    public Oshibka proverit(Derevo.Programma programma) {
        Map<String, Leksema> imena = new HashMap<>();
        for (Derevo.Obyavlenie obyavlenie : programma.obyavleniya()) {
            for (Leksema imya : obyavlenie.imena()) {
                Leksema pervoe = imena.putIfAbsent(klyuch(imya), imya);
                if (pervoe != null) {
                    return new Oshibka("D1", imya, "Имя «%s» объявлено повторно. Первое объявление: строка %d, столбец %d."
                            .formatted(imya.tekst(), pervoe.stroka(), pervoe.stolbec()));
                }
            }
        }

        Deque<Derevo.Operator> operatory = new ArrayDeque<>(programma.operatory());
        while (!operatory.isEmpty()) {
            Derevo.Operator operator = operatory.removeFirst();
            if (operator instanceof Derevo.Prisvaivanie prisvaivanie) {
                Oshibka oshibka = proveritVyrazhenie(prisvaivanie.vyrazhenie(), imena);
                if (oshibka != null) {
                    return oshibka;
                }
                if (!imena.containsKey(klyuch(prisvaivanie.poluchatel()))) {
                    return neObyavleno("D2", prisvaivanie.poluchatel());
                }
            } else if (operator instanceof Derevo.Vybor vybor) {
                Oshibka oshibka = proveritVybor(vybor, imena);
                if (oshibka != null) {
                    return oshibka;
                }
                dobavitVetvi(vybor, operatory);
            }
        }
        return null;
    }

    private static Oshibka proveritVyrazhenie(Derevo.Vyrazhenie vyrazhenie, Map<String, Leksema> imena) {
        Deque<Derevo.Vyrazhenie> operandy = new ArrayDeque<>();
        operandy.push(vyrazhenie);
        while (!operandy.isEmpty()) {
            Derevo.Vyrazhenie operand = operandy.pop();
            if (operand instanceof Derevo.Imya imya && !imena.containsKey(klyuch(imya.leksema()))) {
                return neObyavleno("D4", imya.leksema());
            }
            if (operand instanceof Derevo.Operaciya operaciya) {
                operandy.push(operaciya.pravyy());
                operandy.push(operaciya.levyy());
            }
        }
        return null;
    }

    private static Oshibka proveritVybor(Derevo.Vybor vybor, Map<String, Leksema> imena) {
        if (!imena.containsKey(klyuch(vybor.selektor()))) {
            return neObyavleno("D3", vybor.selektor());
        }
        Set<Integer> metki = new HashSet<>();
        for (Derevo.Variant variant : vybor.varianty()) {
            for (Derevo.Konstanta metka : variant.metki()) {
                if (!metki.add(metka.znachenie())) {
                    return new Oshibka("D5", metka.leksema(),
                            "Метка %d повторяется в этом операторе ВЫБОР.".formatted(metka.znachenie()));
                }
            }
        }
        return null;
    }

    private static void dobavitVetvi(Derevo.Vybor vybor, Deque<Derevo.Operator> operatory) {
        if (vybor.inache() != null) {
            operatory.addFirst(vybor.inache());
        }
        List<Derevo.Variant> varianty = vybor.varianty();
        for (int i = varianty.size() - 1; i >= 0; i--) {
            operatory.addFirst(varianty.get(i).telo());
        }
    }

    private static String klyuch(Leksema imya) {
        return imya.tekst().toLowerCase(Locale.ROOT);
    }

    private static Oshibka neObyavleno(String deystvie, Leksema imya) {
        return new Oshibka(deystvie, imya, "Имя «" + imya.tekst() + "» не объявлено.");
    }
}
