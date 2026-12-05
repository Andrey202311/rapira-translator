package rapira.lexika;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import rapira.sintaksis.LrRazbor;
import rapira.sintaksis.LrRazbor.Deystvie;

public final class ProverkaLrRazbora {
    private static final LrRazbor PARSER = new LrRazbor();

    public static void main(String[] args) {
        Set<String> pravila = new HashSet<>();
        String vsePravila = """
                ИМЕНА a, b;
                ИМЕНА c;
                (a - 3) ** 2 ** 1 + 4 * 3 / 2 -> b;
                ВЫБОР b ИЗ
                    1, 2 : 7 -> c;
                    3 : 8 -> c;
                    ИНАЧЕ 9 -> c;
                ВСЕ;
                КНЦ;
                """;
        for (LrRazbor.Shag shag : uspeh(vsePravila)) {
            if (shag.pravilo() != null) {
                pravila.add(shag.pravilo());
            }
        }
        List<LrRazbor.Shag> bezInache = uspeh("ИМЕНА a; ВЫБОР a ИЗ 1: 2 -> a; ВСЕ; КНЦ;");
        bezInache.stream().map(LrRazbor.Shag::pravilo).filter(java.util.Objects::nonNull).forEach(pravila::add);
        require(pravila.size() == 30, "Охвачено правил: " + pravila);
        require(bezInache.stream().anyMatch(shag -> shag.sostoyanie() == 43
                        && shag.perehod() == 47 && "12.2".equals(shag.pravilo())),
                "Пропущена пустая свёртка состояния 43");
        List<LrRazbor.Shag> stepen = uspeh("ИМЕНА a; 2 ** 3 ** 4 -> a; КНЦ;");
        require(stepen.stream().filter(shag -> "15.2".equals(shag.pravilo())).count() == 2,
                "Степени не свернулись по правилу 15.2");
        require(stepen.stream().filter(shag -> "15.2".equals(shag.pravilo()))
                        .allMatch(shag -> shag.sostoyanie() == 40 && shag.vhod().vid() == VidLeksemy.STRELKA),
                "Степень должна свернуться после чтения правой части");

        oshibka("", 1, 1, VidLeksemy.IMENA);
        oshibka("ИМЕНА a;\n2 + -> a;\nКНЦ;", 2, 5, VidLeksemy.KONSTANTA);
        oshibka("ИМЕНА a;\n2 -> a;\nКНЦ", 3, 4, VidLeksemy.TOCHKA_S_ZAPYATOY);
        oshibka("ИМЕНА a;\n2 -> a;\nКНЦ; a", 3, 6, VidLeksemy.KONEC_VVODA);
        oshibka("ИМЕНА a;\nВЫБОР a ИЗ ВСЕ;\nКНЦ;", 2, 12, VidLeksemy.KONSTANTA);

        var dlinnyy = TablicyRazbora.sobrat(new PotokLeksem(
                "ИМЕНА a; " + "2 ** ".repeat(20_000) + "3 -> a; " + "1 -> a; ".repeat(30_000) + "КНЦ;"));
        require(PARSER.razobrat(dlinnyy.leksemy(), dlinnyy.konecVvoda()) == null, "Длинный вход не разобран");
        require(PARSER.postroitDerevo(dlinnyy.leksemy(), dlinnyy.konecVvoda()).programma().operatory().size() == 30_001,
                "Потеряны операторы длинной программы");
        System.out.println("LR: 30 правил, пустая ветвь, степень, диагностика и длинный вход проверены.");
    }

    private static List<LrRazbor.Shag> uspeh(String kod) {
        var vhod = TablicyRazbora.sobrat(new PotokLeksem(kod));
        require(vhod.oshibka() == null, String.valueOf(vhod.oshibka()));
        List<LrRazbor.Shag> shagi = new ArrayList<>();
        var oshibka = PARSER.razobrat(vhod.leksemy(), vhod.konecVvoda(), shagi::add);
        require(oshibka == null, oshibka == null ? "" : oshibka.soobshchenie());
        require(shagi.get(0).sostoyanie() == 0 && shagi.get(0).perehod() == 3, "Неверный начальный сдвиг");
        require(shagi.get(shagi.size() - 1).deystvie() == Deystvie.DOPUSK, "Нет допуска");
        require(PARSER.postroitDerevo(vhod.leksemy(), vhod.konecVvoda()).programma() != null, "Дерево не построено");
        return shagi;
    }

    private static void oshibka(String kod, int stroka, int stolbec, VidLeksemy ozhidanie) {
        var vhod = TablicyRazbora.sobrat(new PotokLeksem(kod));
        require(vhod.oshibka() == null, String.valueOf(vhod.oshibka()));
        var oshibka = PARSER.razobrat(vhod.leksemy(), vhod.konecVvoda());
        require(oshibka != null, "Ожидалась ошибка: " + kod);
        require(oshibka.naydeno().stroka() == stroka && oshibka.naydeno().stolbec() == stolbec
                        && oshibka.ozhidalos().contains(ozhidanie), oshibka.soobshchenie());
        var rezultat = PARSER.postroitDerevo(vhod.leksemy(), vhod.konecVvoda());
        require(rezultat.programma() == null && oshibka.equals(rezultat.oshibka()), "Режим построения дерева изменил диагностику");
    }

    private static void require(boolean uslovie, String soobshchenie) {
        if (!uslovie) {
            throw new AssertionError(soobshchenie);
        }
    }
}
