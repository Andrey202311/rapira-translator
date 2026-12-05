package rapira.lexika;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

import rapira.semantika.SemanticheskiyAnaliz;
import rapira.sintaksis.Derevo;
import rapira.sintaksis.LrRazbor;

public final class ProverkaSemantiki {
    private static final LrRazbor PARSER = new LrRazbor();
    private static final SemanticheskiyAnaliz SEMANTIKA = new SemanticheskiyAnaliz();

    public static void main(String[] args) throws Exception {
        proveritPriklad("D1-povtor-imeni.rap", "D1", 2, 7);
        proveritPriklad("D2-poluchatel.rap", "D2", 2, 6);
        proveritPriklad("D3-selektor.rap", "D3", 2, 7);
        proveritPriklad("D4-operand.rap", "D4", 2, 1);
        proveritPriklad("D5-povtor-metki.rap", "D5", 5, 5);
        proveritPriklad("OK-imena.rap", null, 0, 0);
        proveritPriklad("OK-vlozhennyy-vybor.rap", null, 0, 0);

        var programma = derevo("ИМЕНА a; 2 ** 3 ** 4 -> a; КНЦ;");
        var prisvaivanie = (Derevo.Prisvaivanie) programma.operatory().get(0);
        var stepen = (Derevo.Operaciya) prisvaivanie.vyrazhenie();
        require(stepen.levyy() instanceof Derevo.Konstanta kon && kon.znachenie() == 2
                && stepen.pravyy() instanceof Derevo.Operaciya, "Степени должны группироваться справа");
        require(SEMANTIKA.proverit(derevo("ИМЕНА a; ВЫБОР a ИЗ 1 : 0 -> a; ИНАЧЕ 0 -> b; ВСЕ; КНЦ;"))
                .deystvie().equals("D2"), "Ветвь ИНАЧЕ не проверена");
        require(SEMANTIKA.proverit(derevo("ИМЕНА a; " + "2 ** ".repeat(20_000) + "3 -> a; КНЦ;")) == null,
                "Не пройдена проверка длинного выражения");
        System.out.println("Семантика: D1–D8, координаты ошибок и длинное выражение проверены.");
    }

    private static void proveritPriklad(String imya, String deystvie, int stroka, int stolbec) throws Exception {
        var oshibka = SEMANTIKA.proverit(derevo(Files.readString(Path.of("primery", "semantika", imya))));
        require(Objects.equals(oshibka == null ? null : oshibka.deystvie(), deystvie), imya + ": " + oshibka);
        if (oshibka != null) {
            require(oshibka.mesto().stroka() == stroka && oshibka.mesto().stolbec() == stolbec, imya + ": " + oshibka);
        }
    }

    private static Derevo.Programma derevo(String kod) {
        var vhod = TablicyRazbora.sobrat(new PotokLeksem(kod));
        require(vhod.oshibka() == null, String.valueOf(vhod.oshibka()));
        var rezultat = PARSER.postroitDerevo(vhod.leksemy(), vhod.konecVvoda());
        require(rezultat.oshibka() == null, String.valueOf(rezultat.oshibka()));
        return rezultat.programma();
    }

    private static void require(boolean uslovie, String soobshchenie) {
        if (!uslovie) {
            throw new AssertionError(soobshchenie);
        }
    }
}
