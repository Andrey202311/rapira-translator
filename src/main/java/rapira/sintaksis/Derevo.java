package rapira.sintaksis;

import java.util.List;

import rapira.lexika.Leksema;

public final class Derevo {
    private Derevo() {
    }

    public record Programma(List<Obyavlenie> obyavleniya, List<Operator> operatory) {
        public Programma {
            obyavleniya = List.copyOf(obyavleniya);
            operatory = List.copyOf(operatory);
        }
    }

    public record Obyavlenie(List<Leksema> imena) {
        public Obyavlenie {
            imena = List.copyOf(imena);
        }
    }

    public sealed interface Operator permits Prisvaivanie, Vybor {
    }

    public record Prisvaivanie(Vyrazhenie vyrazhenie, Leksema poluchatel) implements Operator {
    }

    // inache равно null, если альтернативной ветви нет.
    public record Vybor(Leksema selektor, List<Variant> varianty, Operator inache) implements Operator {
        public Vybor {
            varianty = List.copyOf(varianty);
        }
    }

    public record Variant(List<Konstanta> metki, Operator telo) {
        public Variant {
            metki = List.copyOf(metki);
        }
    }

    public sealed interface Vyrazhenie permits Imya, Konstanta, Operaciya {
    }

    public record Imya(Leksema leksema) implements Vyrazhenie {
    }

    public record Konstanta(Leksema leksema, int znachenie) implements Vyrazhenie {
    }

    public record Operaciya(Vyrazhenie levyy, Leksema znak, Vyrazhenie pravyy) implements Vyrazhenie {
    }
}
