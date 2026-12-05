package rapira.interfeys;

import rapira.lexika.TablicyRazbora;
import rapira.semantika.SemanticheskiyAnaliz;
import rapira.sintaksis.Derevo;
import rapira.sintaksis.LrRazbor;

/** Результаты проверок для текущего текста редактора. */
final class SostoyanieAnaliza {
    private TablicyRazbora leksika;
    private LrRazbor.Rezultat sintaksis;
    private boolean semantikaProverena;
    private DiagnostikaRazbora diagnostika;

    void sbrosit() {
        leksika = null;
        sintaksis = null;
        semantikaProverena = false;
        diagnostika = null;
    }

    void zapisatLeksiku(TablicyRazbora rezultat) {
        sbrosit();
        leksika = rezultat;
        diagnostika = rezultat.oshibka() == null ? null : DiagnostikaRazbora.izLeksiki(rezultat.oshibka());
    }

    void zapisatSintaksis(LrRazbor.Rezultat rezultat) {
        sintaksis = rezultat;
        semantikaProverena = false;
        diagnostika = rezultat.oshibka() == null ? null : DiagnostikaRazbora.izSintaksisa(rezultat.oshibka());
    }

    void zapisatSemantiku(SemanticheskiyAnaliz.Oshibka oshibka) {
        semantikaProverena = true;
        diagnostika = oshibka == null ? null : DiagnostikaRazbora.izSemantiki(oshibka);
    }

    TablicyRazbora leksika() {
        return leksika;
    }

    Derevo.Programma programma() {
        return sintaksis == null ? null : sintaksis.programma();
    }

    DiagnostikaRazbora diagnostika() {
        return diagnostika;
    }

    boolean leksikaProydena() {
        return leksika != null && leksika.konecVvoda() != null;
    }

    boolean sintaksisProveren() {
        return sintaksis != null;
    }

    boolean semantikaProverena() {
        return semantikaProverena;
    }

    boolean mozhnoGenerirovat() {
        return programma() != null && semantikaProverena && diagnostika == null;
    }
}
