package rapira.lexika;

import static rapira.lexika.VidLeksemy.*;

public final class ProverkaPotoka {
    public static void main(String[] argumenty) throws OshibkaLeksiki {
        proveritVidy("имена ВыБоР Из иНаЧе всЕ кнц Ё A1 выбор1 0 255 0000255 + - * / ** -> , ; : ( )",
                IMENA, VYBOR, IZ, INACHE, VSE, KNC,
                IDENTIFIKATOR, IDENTIFIKATOR, IDENTIFIKATOR,
                KONSTANTA, KONSTANTA, KONSTANTA,
                PLUS, MINUS, UMNOZHENIE, DELENIE, STEPEN, STRELKA,
                ZAPYATAYA, TOCHKA_S_ZAPYATOY, DVOETOCHIE, LEVAYA_SKOBKA, PRAVAYA_SKOBKA);
        proveritVidy("ABC123 Яё0z 1->a 2***3 //", IDENTIFIKATOR, IDENTIFIKATOR,
                KONSTANTA, STRELKA, IDENTIFIKATOR, KONSTANTA, STEPEN, UMNOZHENIE,
                KONSTANTA, DELENIE, DELENIE);
        proveritVidy("");

        PotokLeksem pozicii = new PotokLeksem(" \tЁ\r\n  07\rА\n");
        ravenstvo(new Leksema(IDENTIFIKATOR, "Ё", 1, 3), pozicii.sleduyushchaya());
        ravenstvo(new Leksema(KONSTANTA, "07", 2, 3), pozicii.sleduyushchaya());
        ravenstvo(new Leksema(IDENTIFIKATOR, "А", 3, 1), pozicii.sleduyushchaya());
        ravenstvo(new Leksema(KONEC_VVODA, "", 4, 1), pozicii.sleduyushchaya());

        proveritOshibku("\r\n ABC1234", 2, 2, "шести");
        proveritOshibku("ИМЕНА123", 1, 1, "шести");
        proveritOshibku("x 256", 1, 3, "0–255");
        proveritOshibku("99999999999999999999", 1, 1, "0–255");
        proveritOshibku("000000256", 1, 1, "0–255");
        proveritOshibku("x_y", 1, 2, "U+005F");
        proveritOshibku("- >", 1, 3, "только");
        proveritOshibku("x\u00A0", 1, 2, "U+00A0");
        proveritOshibku("x😀", 1, 2, "U+1F600");

        String fragment = "имена Ё1; 000255->Ё1;\r\n";
        int povtory = 100_000;
        PotokLeksem bolshoy = new PotokLeksem(fragment.repeat(povtory));
        int kolichestvo = 0;
        Leksema leksema;
        while ((leksema = bolshoy.sleduyushchaya()).vid() != KONEC_VVODA) {
            kolichestvo++;
        }
        ravenstvo(700_000, kolichestvo);
        ravenstvo(new Leksema(KONEC_VVODA, "", povtory + 1, 1), leksema);
        System.out.println("Проверки пройдены. В длинном потоке: " + kolichestvo + " токенов.");
    }

    private static void proveritVidy(String tekst, VidLeksemy... vidy) throws OshibkaLeksiki {
        PotokLeksem potok = new PotokLeksem(tekst);
        for (VidLeksemy vid : vidy) {
            ravenstvo(vid, potok.sleduyushchaya().vid());
        }
        ravenstvo(KONEC_VVODA, potok.sleduyushchaya().vid());
    }

    private static void proveritOshibku(String tekst, int stroka, int stolbec, String fragment) {
        PotokLeksem potok = new PotokLeksem(tekst);
        try {
            while (potok.sleduyushchaya().vid() != KONEC_VVODA) {
                // Возможны корректные токены до первой ошибки.
            }
        } catch (OshibkaLeksiki e) {
            ravenstvo(stroka, e.stroka());
            ravenstvo(stolbec, e.stolbec());
            if (!e.getMessage().contains(fragment)) {
                throw new AssertionError(e.getMessage());
            }
            return;
        }
        throw new AssertionError("Ожидалась ошибка для: " + tekst);
    }

    private static void ravenstvo(Object ozhidaemoe, Object poluchennoe) {
        if (!ozhidaemoe.equals(poluchennoe)) {
            throw new AssertionError("Ожидалось: " + ozhidaemoe + ", получено: " + poluchennoe);
        }
    }
}
