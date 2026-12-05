package rapira.interfeys;

import java.io.IOException;
import java.io.UncheckedIOException;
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
            Map.entry("01-0-i-255-imya6.rap", "0, 255 и имя из 6 букв"),
            Map.entry("02-chislo-256.rap", "Число 256"),
            Map.entry("03-imya7.rap", "Имя из 7 символов"),
            Map.entry("01-simvol.rap", "Недопустимый символ"),
            Map.entry("02-imya.rap", "Слишком длинное имя"),
            Map.entry("01-net-metki.rap", "Пропущена метка ВЫБОР"),
            Map.entry("02-net-razdelitelya.rap", "Пропущен разделитель"),
            Map.entry("D1-povtor-imeni.rap", "D1 · Повтор имени"),
            Map.entry("D2-poluchatel.rap", "D2 · Имя получателя"),
            Map.entry("D3-selektor.rap", "D3 · Имя селектора"),
            Map.entry("D4-operand.rap", "D4 · Имя операнда"),
            Map.entry("D5-povtor-metki.rap", "D5 · Повтор метки"),
            Map.entry("OK-imena.rap", "Объявленные имена"),
            Map.entry("OK-vlozhennyy-vybor.rap", "Метки вложенного ВЫБОР"));

    record Primer(Path put, String nazvanie, String gruppa) { }

    private SpisokPrimerov() { }

    static List<Primer> zagruzit(Path koren) {
        List<Primer> primery = new ArrayList<>();
        dobavitGruppu(primery, koren, "Корректные");
        dobavitGruppu(primery, koren.resolve("granicy"), "Граничные");
        dobavitGruppu(primery, koren.resolve("oshibki/leksika"), "Ошибки лексики");
        dobavitGruppu(primery, koren.resolve("oshibki/grammatika"), "Ошибки синтаксиса");
        dobavitGruppu(primery, koren.resolve("semantika"), "Семантика");
        return primery;
    }

    private static void dobavitGruppu(List<Primer> primery, Path papka, String gruppa) {
        try (var fayly = Files.list(papka)) {
            List<Path> puti = fayly.filter(Files::isRegularFile)
                    .filter(put -> put.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".rap"))
                    .sorted()
                    .toList();
            for (int i = 0; i < puti.size(); i++) {
                Path put = puti.get(i);
                String imya = put.getFileName().toString();
                primery.add(new Primer(put, NAZVANIYA.getOrDefault(imya, imya), i == 0 ? gruppa : ""));
            }
        } catch (IOException | UncheckedIOException e) {
            // Остальные группы можно показать и без этой папки.
        }
    }
}
