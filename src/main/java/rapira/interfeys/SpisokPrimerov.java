package rapira.interfeys;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class SpisokPrimerov {
    private static final Map<String, String> NAZVANIYA = Map.ofEntries(
            Map.entry("01-minimum.rap", "Простейшая программа"),
            Map.entry("02-operacii.rap", "Арифметика"),
            Map.entry("03-vybor.rap", "Оператор ВЫБОР"),
            Map.entry("04-registry.rap", "Регистр имён"),
            Map.entry("05-vlozhennyy-vybor.rap", "Вложенный ВЫБОР"),
            Map.entry("06-stepen.rap", "Возведение в степень"),
            Map.entry("07-obyavleniya.rap", "Объявление переменных"),
            Map.entry("granicy/01-0-i-255-imya6.rap", "0, 255 и имя из 6 букв"),
            Map.entry("granicy/02-chislo-256.rap", "Число 256"),
            Map.entry("granicy/03-imya7.rap", "Имя из 7 символов"),
            Map.entry("oshibki/leksika/01-simvol.rap", "Недопустимый символ"),
            Map.entry("oshibki/leksika/02-imya.rap", "Слишком длинное имя"),
            Map.entry("oshibki/grammatika/01-net-metki.rap", "Пропущена метка ВЫБОР"),
            Map.entry("oshibki/grammatika/02-net-razdelitelya.rap", "Пропущен разделитель"),
            Map.entry("semantika/D1-povtor-imeni.rap", "D1 · Повтор имени"),
            Map.entry("semantika/D2-poluchatel.rap", "D2 · Имя получателя"),
            Map.entry("semantika/D3-selektor.rap", "D3 · Имя селектора"),
            Map.entry("semantika/D4-operand.rap", "D4 · Имя операнда"),
            Map.entry("semantika/D5-povtor-metki.rap", "D5 · Повтор метки"),
            Map.entry("semantika/OK-imena.rap", "Объявленные имена"),
            Map.entry("semantika/OK-vlozhennyy-vybor.rap", "Метки вложенного ВЫБОР"));

    record Primer(Path put, String nazvanie, String gruppa) { }

    private SpisokPrimerov() { }

    static Path papkaProekta() {
        return Path.of("primery").toAbsolutePath().normalize();
    }

    private static Path papkaPolzovatelya() {
        return Path.of(System.getProperty("user.home"), ".rapira", "primery").toAbsolutePath().normalize();
    }

    static boolean zashchishchennyyPut(Path put, Path realnyyPut) throws IOException {
        return vPapke(put, realnyyPut, papkaProekta()) || vPapke(put, realnyyPut, papkaPolzovatelya());
    }

    private static boolean vPapke(Path put, Path realnyyPut, Path papka) throws IOException {
        return put.startsWith(papka) || realnyyPut.startsWith(papka)
                || (Files.isDirectory(papka) && realnyyPut.startsWith(papka.toRealPath()));
    }

    static List<Primer> zagruzitDostupnye(Path papkaProekta) {
        List<Primer> primery = zagruzit(papkaProekta);
        if (!primery.isEmpty()) {
            return primery;
        }
        Path papkaPolzovatelya = papkaPolzovatelya();
        for (String imya : NAZVANIYA.keySet()) {
            Path put = papkaPolzovatelya.resolve(imya);
            if (Files.exists(put)) {
                continue;
            }
            try (var resurs = SpisokPrimerov.class.getResourceAsStream("/primery/" + imya)) {
                if (resurs != null) {
                    Files.createDirectories(put.getParent());
                    Files.copy(resurs, put);
                }
            } catch (FileAlreadyExistsException e) {
                // Другой экземпляр приложения уже подготовил этот пример.
            } catch (IOException e) {
                // Показываем доступные примеры, даже если один файл не удалось подготовить.
            }
        }
        return zagruzit(papkaPolzovatelya);
    }

    static List<Primer> zagruzit(Path koren) {
        List<Primer> primery = new ArrayList<>();
        dobavitGruppu(primery, koren, "", "Корректные");
        dobavitGruppu(primery, koren, "granicy", "Граничные");
        dobavitGruppu(primery, koren, "oshibki/leksika", "Ошибки лексики");
        dobavitGruppu(primery, koren, "oshibki/grammatika", "Ошибки синтаксиса");
        dobavitGruppu(primery, koren, "semantika", "Семантика");
        return primery;
    }

    private static void dobavitGruppu(List<Primer> primery, Path koren, String podpapka, String gruppa) {
        try (var fayly = Files.list(koren.resolve(podpapka))) {
            List<Path> puti = fayly.filter(Files::isRegularFile)
                    .filter(put -> put.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".rap"))
                    .sorted()
                    .toList();
            for (int i = 0; i < puti.size(); i++) {
                Path put = puti.get(i);
                String imya = put.getFileName().toString();
                primery.add(new Primer(put, NAZVANIYA.getOrDefault(podpapka.isEmpty() ? imya : podpapka + "/" + imya, imya), i == 0 ? gruppa : ""));
            }
        } catch (IOException | UncheckedIOException e) {
            // Остальные группы можно показать и без этой папки.
        }
    }
}
