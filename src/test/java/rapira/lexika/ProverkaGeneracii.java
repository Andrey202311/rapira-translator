package rapira.lexika;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import rapira.generaciya.EksportBaytkoda;
import rapira.semantika.SemanticheskiyAnaliz;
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
        System.out.println("JVM: 6 классов проверены и выполнены. Результаты: " + papka);
    }

    private static void proverit(Path papka, String kod, String ozhidanie, String... instrukcii) throws Exception {
        var vhod = TablicyRazbora.sobrat(new PotokLeksem(kod));
        require(vhod.oshibka() == null, String.valueOf(vhod.oshibka()));
        var rezultat = new LrRazbor().postroitDerevo(vhod.leksemy(), vhod.konecVvoda());
        require(rezultat.oshibka() == null, String.valueOf(rezultat.oshibka()));
        var oshibka = new SemanticheskiyAnaliz().proverit(rezultat.programma());
        require(oshibka == null, String.valueOf(oshibka));
        var fayly = EksportBaytkoda.sohranit(rezultat.programma(), papka);
        byte[] klass = Files.readAllBytes(fayly.klass());
        require(klass[6] == 0 && klass[7] == 61, "Ожидался формат class-файла Java 17");
        String listing = Files.readString(fayly.listing());
        for (String instrukciya : instrukcii) {
            require(listing.contains(instrukciya), "В листинге отсутствует " + instrukciya);
        }

        Path java = Path.of(System.getProperty("java.home"), "bin", "java");
        Process process = new ProcessBuilder(java.toString(), "-Dfile.encoding=UTF-8", "-Xverify:all", "-cp",
                fayly.klass().getParent().toString(), "RapiraGenerated").redirectErrorStream(true).start();
        if (!process.waitFor(15, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new AssertionError("Сгенерированный класс не завершил выполнение");
        }
        String vyvod = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        require(process.exitValue() == 0 && vyvod.equals(ozhidanie), "Неожиданный вывод:\n" + vyvod);
        require(!EksportBaytkoda.sohranit(rezultat.programma(), papka).klass().equals(fayly.klass()),
                "Повторная генерация перезаписала предыдущий класс");
    }

    private static void require(boolean uslovie, String soobshchenie) {
        if (!uslovie) {
            throw new AssertionError(soobshchenie);
        }
    }
}
