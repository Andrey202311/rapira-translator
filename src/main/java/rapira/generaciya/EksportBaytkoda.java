package rapira.generaciya;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.spi.ToolProvider;

import org.objectweb.asm.ClassTooLargeException;
import org.objectweb.asm.MethodTooLargeException;

import rapira.sintaksis.Derevo;

/** Сохраняет байткод семантически проверенной программы и его дизассемблированный листинг. */
public final class EksportBaytkoda {
    private EksportBaytkoda() {
    }

    public record Rezultat(Path klass, Path listing, String tekstListinga) {
    }

    public static Rezultat sohranit(Derevo.Programma programma, Path papkaNaznacheniya) throws IOException {
        return sohranit(programma, papkaNaznacheniya, "RapiraGenerated.rap");
    }

    /**
     * Записывает класс в отдельную папку и сохраняет листинг, полученный через javap.
     *
     * @param programma дерево после семантической проверки
     * @param papkaNaznacheniya существующий каталог для результатов генерации
     * @param imyaIshodnika имя исходного файла для атрибута SourceFile
     * @return пути к классу и листингу, а также текст листинга для интерфейса
     * @throws IOException если класс или листинг не удалось сформировать либо сохранить
     */
    public static Rezultat sohranit(Derevo.Programma programma, Path papkaNaznacheniya, String imyaIshodnika)
            throws IOException {
        ToolProvider javap = ToolProvider.findFirst("javap")
                .orElseThrow(() -> new IOException("В используемом JDK отсутствует javap."));
        byte[] baytkod;
        try {
            baytkod = new GeneratorBaytkoda().sformirovat(programma, imyaIshodnika);
        } catch (ClassTooLargeException | MethodTooLargeException e) {
            throw new IOException("Размер программы превышает ограничение JVM для одного сгенерированного класса или метода.", e);
        }

        Path papka = Files.createTempDirectory(papkaNaznacheniya.toAbsolutePath(), "rapira-");
        String imya = GeneratorBaytkoda.CLASS_NAME;
        Path klass = papka.resolve(imya + ".class");
        Path listing = papka.resolve(imya + ".javap.txt");
        try {
            Files.write(klass, baytkod);
            StringWriter vyvod = new StringWriter();
            StringWriter oshibki = new StringWriter();
            int kod = javap.run(new PrintWriter(vyvod), new PrintWriter(oshibki),
                    "-classpath", papka.toString(), "-c", "-l", "-p", "-s", imya);
            if (kod != 0) {
                throw new IOException("Не удалось подготовить листинг javap. " + oshibki.toString().strip());
            }
            // У javap на Windows внутри lookupswitch встречается двойной CR.
            String tekstListinga = vyvod.toString().replace("\r", "");
            Files.writeString(listing, tekstListinga);
            return new Rezultat(klass, listing, tekstListinga);
        } catch (IOException | RuntimeException e) {
            for (Path put : new Path[]{listing, klass, papka}) {
                try {
                    Files.deleteIfExists(put);
                } catch (IOException cleanup) {
                    e.addSuppressed(cleanup);
                }
            }
            throw e;
        }
    }
}
