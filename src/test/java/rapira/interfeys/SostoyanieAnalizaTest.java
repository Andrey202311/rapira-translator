package rapira.interfeys;

import org.junit.jupiter.api.Test;
import rapira.lexika.PotokLeksem;
import rapira.lexika.TablicyRazbora;
import rapira.semantika.SemanticheskiyAnaliz;
import rapira.sintaksis.LrRazbor;

import static org.junit.jupiter.api.Assertions.*;

class SostoyanieAnalizaTest {
    @Test
    void diagnostikaSoderzhitSostoyanieLR() {
        var analiz = new SostoyanieAnaliza();
        var leksika = TablicyRazbora.sobrat(new PotokLeksem("ИМЕНА a; 1 2 -> a; КНЦ;"));
        analiz.zapisatLeksiku(leksika);
        var rezultat = new LrRazbor().postroitDerevo(leksika.leksemy(), leksika.konecVvoda());
        analiz.zapisatSintaksis(rezultat);
        assertNotNull(rezultat.oshibka());
        var diagnostika = analiz.diagnostika();
        assertEquals(rezultat.oshibka().naydeno().stroka(), diagnostika.stroka());
        assertEquals(rezultat.oshibka().naydeno().stolbec(), diagnostika.stolbec());
        assertTrue(diagnostika.soobshchenie().contains("Состояние LR: " + rezultat.oshibka().sostoyanie() + "."));
        assertFalse(diagnostika.ozhidanie().isEmpty());
        assertFalse(analiz.mozhnoGenerirovat());
    }

    @Test
    void sbrosUdalyaetRezultatyPredydushchegoTeksta() {
        var analiz = new SostoyanieAnaliza();
        var leksika = TablicyRazbora.sobrat(new PotokLeksem("ИМЕНА a; 1 -> a; КНЦ;"));
        analiz.zapisatLeksiku(leksika);
        var rezultat = new LrRazbor().postroitDerevo(leksika.leksemy(), leksika.konecVvoda());
        analiz.zapisatSintaksis(rezultat);
        analiz.zapisatSemantiku(new SemanticheskiyAnaliz().proverit(rezultat.programma()));
        assertTrue(analiz.mozhnoGenerirovat());
        analiz.sbrosit();
        assertFalse(analiz.mozhnoGenerirovat());
        assertFalse(analiz.sintaksisProveren());
        assertFalse(analiz.semantikaProverena());
        assertNull(analiz.leksika());
        assertNull(analiz.programma());
        assertNull(analiz.diagnostika());
    }
}
