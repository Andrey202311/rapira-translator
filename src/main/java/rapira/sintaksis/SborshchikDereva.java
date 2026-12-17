package rapira.sintaksis;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import rapira.lexika.Leksema;

import static rapira.sintaksis.Derevo.*;

final class SborshchikDereva {
    private Object[] stek = new Object[32];
    private int razmer;

    void sdvig(Leksema leksema) {
        polozhit(leksema);
    }

    // Стек значений повторяет структуру стека разбора, но хранит лексемы и узлы.
    // Каждая свёртка заменяет значения правой части одним результатом продукции.
    void svertka(LrTablica.Pravilo pravilo) {
        int nachalo = razmer - pravilo.dlina();
        Object uzel = switch (pravilo.nomer()) {
            case "1" -> new Programma(spisok(stek[nachalo]), spisok(stek[nachalo + 1]));
            case "2.1", "4.1", "5.1", "9.1" -> novyySpisok(stek[nachalo]);
            case "2.2", "5.2", "9.2" -> dobavit(stek[nachalo], stek[nachalo + 1]);
            case "3" -> new Obyavlenie(spisok(stek[nachalo + 1]));
            case "4.2" -> dobavit(stek[nachalo], stek[nachalo + 2]);
            case "6.1", "6.2", "13.1", "14.1", "15.1" -> stek[nachalo];
            case "7" -> new Prisvaivanie((Vyrazhenie) stek[nachalo], (Leksema) stek[nachalo + 2]);
            case "8" -> new Vybor((Leksema) stek[nachalo + 1], spisok(stek[nachalo + 3]),
                    (Operator) stek[nachalo + 4]);
            case "10" -> new Variant(spisok(stek[nachalo]), (Operator) stek[nachalo + 2]);
            case "11.1" -> novyySpisok(konstanta(nachalo));
            case "11.2" -> dobavit(stek[nachalo], konstanta(nachalo + 2));
            case "12.1", "16.3" -> stek[nachalo + 1];
            case "12.2" -> null;
            case "13.2", "13.3", "14.2", "14.3", "15.2" -> new Operaciya((Vyrazhenie) stek[nachalo],
                    (Leksema) stek[nachalo + 1], (Vyrazhenie) stek[nachalo + 2]);
            case "16.1" -> new Imya((Leksema) stek[nachalo]);
            case "16.2" -> konstanta(nachalo);
            default -> throw new IllegalStateException("Нет действия для правила " + pravilo.nomer());
        };
        Arrays.fill(stek, nachalo, razmer, null);
        razmer = nachalo;
        polozhit(uzel);
    }

    Programma programma() {
        return (Programma) stek[0];
    }

    private Konstanta konstanta(int indeks) {
        Leksema leksema = (Leksema) stek[indeks];
        return new Konstanta(leksema, Integer.parseInt(leksema.tekst()));
    }

    private void polozhit(Object znachenie) {
        if (razmer == stek.length) {
            stek = Arrays.copyOf(stek, stek.length * 2);
        }
        stek[razmer++] = znachenie;
    }

    private static List<Object> novyySpisok(Object pervyy) {
        List<Object> spisok = new ArrayList<>();
        spisok.add(pervyy);
        return spisok;
    }

    private static List<Object> dobavit(Object spisok, Object znachenie) {
        List<Object> elementy = spisok(spisok);
        elementy.add(znachenie);
        return elementy;
    }

    // Тип списка определяется продукцией, которая собрала его на предыдущей свёртке.
    @SuppressWarnings("unchecked")
    private static <T> List<T> spisok(Object znachenie) {
        return (List<T>) znachenie;
    }
}
