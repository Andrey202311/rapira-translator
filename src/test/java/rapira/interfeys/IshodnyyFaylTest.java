package rapira.interfeys;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IshodnyyFaylTest {
    @TempDir Path papka;

    @Test
    void sohranenieSleduetFormatuFayla() throws IOException {
        Path put = papka.resolve("test.rap");
        for (String perevod : List.of("\n", "\r\n", "\r")) {
            for (String bom : List.of("", "\uFEFF")) {
                Files.writeString(put, bom + "ИМЕНА а;" + perevod + "КНЦ;");
                var prochitannyy = IshodnyyFayl.otkryt(put);
                assertEquals("ИМЕНА а;" + perevod + "КНЦ;", prochitannyy.kod());
                var fayl = prochitannyy.fayl().sohranit("ИМЕНА б;\nКНЦ;");
                assertEquals(bom + "ИМЕНА б;" + perevod + "КНЦ;", Files.readString(put));
                fayl.sohranit("ИМЕНА в;\nКНЦ;");
                assertEquals(bom + "ИМЕНА в;" + perevod + "КНЦ;", Files.readString(put));
            }
        }
    }

    @Test
    void kopiyaSohranyaetFormatIOtkryvaetsyaDlyaPravok() throws IOException {
        Path original = papka.resolve("original.rap");
        String ishodnyyTekst = "\uFEFFИМЕНА а;\r\nКНЦ;";
        Files.writeString(original, ishodnyyTekst);
        var fayl = IshodnyyFayl.otkryt(original).fayl();

        Path kopiya = papka.resolve("kopiya.rap");
        var sohranennaya = fayl.sohranitKopiyu(kopiya, "ИМЕНА б;\nКНЦ;");
        assertEquals(kopiya, sohranennaya.put());
        assertEquals("\uFEFFИМЕНА б;\r\nКНЦ;", Files.readString(kopiya));
        assertThrows(IOException.class, () -> fayl.sohranitKopiyu(kopiya, "Другой текст"));
        assertEquals("\uFEFFИМЕНА б;\r\nКНЦ;", Files.readString(kopiya));
        sohranennaya.sohranit("ИМЕНА в;\nКНЦ;");
        assertEquals("\uFEFFИМЕНА в;\r\nКНЦ;", Files.readString(kopiya));
        assertEquals(ishodnyyTekst, Files.readString(original));
    }

    @Test
    void sohraneniePriVneshnemIzmenenii() throws IOException {
        Path put = papka.resolve("test.rap");
        Files.writeString(put, "Исходная версия");
        var fayl = IshodnyyFayl.otkryt(put).fayl();
        Files.writeString(put, "Изменение с диска");
        assertThrows(IshodnyyFayl.KonfliktVersiy.class, () -> fayl.sohranit("Изменение в редакторе"));
        assertEquals("Изменение с диска", Files.readString(put));
        try (var spisok = Files.list(papka)) {
            assertEquals(List.of(put), spisok.toList());
        }
    }

    @Test
    void kopiyaPosleKonflikta() throws IOException {
        Path put = papka.resolve("original.rap");
        Files.writeString(put, "Исходная версия");
        var fayl = IshodnyyFayl.otkryt(put).fayl();
        Files.writeString(put, "Изменение с диска");
        assertThrows(IshodnyyFayl.KonfliktVersiy.class, () -> fayl.sohranit("Правки"));
        Path kopiya = papka.resolve("kopiya.rap");
        var sohranennaya = fayl.sohranitKopiyu(kopiya, "Правки");
        assertEquals("Изменение с диска", Files.readString(put));
        assertEquals("Правки", Files.readString(kopiya));
        sohranennaya.sohranit("Следующая редакция");
        assertEquals("Следующая редакция", Files.readString(kopiya));
    }

    @Test
    void ishodnikUdalen() throws IOException {
        Path put = papka.resolve("original.rap");
        Files.writeString(put, "Исходная версия");
        var fayl = IshodnyyFayl.otkryt(put).fayl();
        Files.delete(put);
        assertThrows(IshodnyyFayl.KonfliktVersiy.class, () -> fayl.sohranit("Правки"));
        Path kopiya = papka.resolve("kopiya.rap");
        fayl.sohranitKopiyu(kopiya, "Правки");
        assertEquals("Правки", Files.readString(kopiya));
        try (var spisok = Files.list(papka)) {
            assertEquals(List.of(kopiya), spisok.toList());
        }
    }

    @Test
    void nevalidnyyTekstNeZamenyaetsyaPriSohranenii() throws IOException {
        Path put = papka.resolve("test.rap");
        Files.writeString(put, "КНЦ;");
        var fayl = IshodnyyFayl.otkryt(put).fayl();
        assertThrows(CharacterCodingException.class, () -> fayl.sohranit("\uD800"));
        assertEquals("КНЦ;", Files.readString(put));

        Files.write(put, new byte[]{(byte) 0xC0});
        assertThrows(CharacterCodingException.class, () -> IshodnyyFayl.otkryt(put));
    }
}
