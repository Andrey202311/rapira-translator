package rapira.interfeys;

import rapira.lexika.OshibkaLeksiki;
import rapira.lexika.Leksema;
import rapira.lexika.VidLeksemy;

import java.util.stream.Collectors;

import rapira.sintaksis.LrRazbor;
import rapira.semantika.SemanticheskiyAnaliz;

record DiagnostikaRazbora(String zagolovok, int stroka, int stolbec, String soobshchenie, String ozhidanie) {
    static DiagnostikaRazbora izLeksiki(OshibkaLeksiki oshibka) {
        String prichina = oshibka.prichina();
        String soobshchenie = Character.toUpperCase(prichina.charAt(0)) + prichina.substring(1) + ".";
        return new DiagnostikaRazbora("Лексическая ошибка", oshibka.stroka(), oshibka.stolbec(),
                soobshchenie, "");
    }

    static DiagnostikaRazbora izSintaksisa(LrRazbor.Oshibka oshibka) {
        Leksema naydeno = oshibka.naydeno();
        String fragment = naydeno.tekst();
        if (fragment.length() > 32) {
            fragment = fragment.substring(0, 32) + "…";
        }
        String soobshchenie = naydeno.vid() == VidLeksemy.KONEC_VVODA
                ? "Неожиданный конец файла."
                : "Неожиданный токен «" + fragment + "».";
        String ozhidanie = oshibka.ozhidalos().stream()
                .map(DiagnostikaRazbora::nazvanieTokena)
                .collect(Collectors.joining(", "));
        return new DiagnostikaRazbora("Синтаксическая ошибка", naydeno.stroka(), naydeno.stolbec(),
                soobshchenie + " Состояние LR: " + oshibka.sostoyanie() + ".", ozhidanie.isEmpty() ? "" : "Ожидалось: " + ozhidanie + ".");
    }

    static DiagnostikaRazbora izSemantiki(SemanticheskiyAnaliz.Oshibka oshibka) {
        return new DiagnostikaRazbora("Семантическая ошибка · " + oshibka.deystvie(),
                oshibka.mesto().stroka(), oshibka.mesto().stolbec(), oshibka.soobshchenie(), "");
    }

    private static String nazvanieTokena(VidLeksemy vid) {
        return switch (vid) {
            case IDENTIFIKATOR -> "идентификатор";
            case KONSTANTA -> "числовая константа";
            case KONEC_VVODA -> "конец файла";
            default -> "«" + vid.terminal() + "»";
        };
    }
}
