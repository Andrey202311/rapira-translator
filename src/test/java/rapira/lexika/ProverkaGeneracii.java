package rapira.lexika;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import rapira.generaciya.EksportBaytkoda;
import rapira.semantika.SemanticheskiyAnaliz;
import rapira.sintaksis.Derevo;
import rapira.sintaksis.LrRazbor;

public final class ProverkaGeneracii {
    public static void main(String[] args) throws Exception {
        Path papka = args.length == 0 ? Files.createTempDirectory("proverka-rapiry-") : Path.of(args[0]);
        proverit(papka, Files.readString(Path.of("primery/02-operacii.rap")), "a=255\nb=515\n", "idiv", "sipush", "imul");
        proverit(papka, Files.readString(Path.of("primery/03-vybor.rap")), "k=3\nd=30\n", "lookupswitch");
        proverit(papka, Files.readString(Path.of("primery/05-vlozhennyy-vybor.rap")), "a=1\nb=2\nc=7\n", "lookupswitch");
        proverit(papka, Files.readString(Path.of("primery/06-stepen.rap")), "a=512\n", "invokestatic", "powInt");
        proverit(papka, "ИМЕНА а, d; 7 -> А; ВЫБОР а ИЗ 2: 99 -> d; ИНАЧЕ 31 -> d; ВСЕ; КНЦ;",
                "а=7\nd=31\n", "lookupswitch");
        proverit(papka, "ИМЕНА a, d; 7 -> a; ВЫБОР a ИЗ 2: 99 -> d; ВСЕ; КНЦ;", "a=7\nd=0\n", "lookupswitch");

        var imena = IntStream.range(0, 1000).mapToObj(i -> "a" + i).toList();
        String kod = "ИМЕНА " + String.join(", ", imena) + "; 1 -> a999; КНЦ;";
        String vyvod = imena.stream().map(imya -> imya + (imya.equals("a999") ? "=1\n" : "=0\n"))
                .collect(Collectors.joining());
        proverit(papka, kod, vyvod, "istore_w");
        proverit(papka, "ИМЕНА a,b,c,d,e; 2 ** 31 -> a; 0 ** 0 -> b; (0 - 7) / 3 -> c; d + 1 -> e; КНЦ;",
                "a=-2147483648\nb=1\nc=-2\nd=0\ne=1\n", "idiv", "powInt", "LineNumberTable");
        proveritOshibku(papka, "ИМЕНА a;\n1\n/\n0 -> a;\nКНЦ;", "/ by zero", 3);
        proveritOshibku(papka, "ИМЕНА a;\n2\n**\n(0 - 1) -> a;\nКНЦ;", "Отрицательная степень", 3);
        proveritLimitMetoda(papka);
        System.out.println("JVM: выполнено 8 корректных классов, проверены 2 ошибки исполнения и лимит размера метода. Результаты: " + papka);
    }

    private static void proverit(Path papka, String kod, String ozhidanie, String... instrukcii) throws Exception {
        var programma = razobrat(kod);
        var fayly = EksportBaytkoda.sohranit(programma, papka);
        byte[] klass = Files.readAllBytes(fayly.klass());
        require(klass[6] == 0 && klass[7] == 61, "Ожидался формат class-файла Java 17");
        String listing = Files.readString(fayly.listing());
        require(listing.equals(fayly.tekstListinga()), "Текст для просмотра отличается от сохранённого листинга");
        for (String instrukciya : instrukcii) {
            require(listing.contains(instrukciya), "В листинге отсутствует " + instrukciya);
        }

        var rezultat = vypolnit(fayly.klass());
        require(rezultat.kod() == 0 && rezultat.vyvod().equals(ozhidanie), "Неожиданный вывод:\n" + rezultat.vyvod());
        require(!EksportBaytkoda.sohranit(programma, papka).klass().equals(fayly.klass()),
                "Повторная генерация перезаписала предыдущий класс");
    }

    private static void proveritOshibku(Path papka, String kod, String ozhidanie, int stroka) throws Exception {
        var fayly = EksportBaytkoda.sohranit(razobrat(kod), papka, "test.rap");
        require(fayly.tekstListinga().contains("LineNumberTable"), "В листинге нет номеров строк");
        var rezultat = vypolnit(fayly.klass());
        require(rezultat.kod() != 0 && rezultat.vyvod().contains("ArithmeticException")
                && rezultat.vyvod().contains(ozhidanie)
                && rezultat.vyvod().contains("RapiraGenerated.main(test.rap:" + stroka + ")"),
                "Неожиданная диагностика JVM:\n" + rezultat.vyvod());
    }

    private record Ispolnenie(int kod, String vyvod) { }

    private static Ispolnenie vypolnit(Path klass) throws Exception {
        Path java = Path.of(System.getProperty("java.home"), "bin", "java");
        Path stdout = klass.resolveSibling("stdout.txt");
        Process process = new ProcessBuilder(java.toString(), "-Dfile.encoding=UTF-8", "-Xverify:all", "-cp",
                klass.getParent().toString(), "RapiraGenerated")
                .redirectErrorStream(true).redirectOutput(stdout.toFile()).start();
        if (!process.waitFor(15, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new AssertionError("Сгенерированный класс не завершил выполнение");
        }
        String vyvod = Files.readString(stdout, StandardCharsets.UTF_8).replace("\r\n", "\n");
        return new Ispolnenie(process.exitValue(), vyvod);
    }

    private static void proveritLimitMetoda(Path papka) throws IOException {
        Path vyhod = Files.createTempDirectory(papka, "limit-");
        var programma = razobrat("ИМЕНА a; " + "1 -> a; ".repeat(33_000) + "КНЦ;");
        try {
            EksportBaytkoda.sohranit(programma, vyhod);
            throw new AssertionError("Ожидалось превышение размера метода JVM");
        } catch (IOException e) {
            require(e.getMessage().contains("Размер программы превышает ограничение JVM"), e.toString());
        }
        try (var fayly = Files.list(vyhod)) {
            require(fayly.findAny().isEmpty(), "После ошибки остался неполный результат");
        }
    }

    private static Derevo.Programma razobrat(String kod) {
        var vhod = TablicyRazbora.sobrat(new PotokLeksem(kod));
        require(vhod.oshibka() == null, String.valueOf(vhod.oshibka()));
        var rezultat = new LrRazbor().postroitDerevo(vhod.leksemy(), vhod.konecVvoda());
        require(rezultat.oshibka() == null, String.valueOf(rezultat.oshibka()));
        var oshibka = new SemanticheskiyAnaliz().proverit(rezultat.programma());
        require(oshibka == null, String.valueOf(oshibka));
        return rezultat.programma();
    }

    private static void require(boolean uslovie, String soobshchenie) {
        if (!uslovie) {
            throw new AssertionError(soobshchenie);
        }
    }
}
