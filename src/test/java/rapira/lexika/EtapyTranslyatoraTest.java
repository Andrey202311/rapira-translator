package rapira.lexika;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EtapyTranslyatoraTest {
    @Test
    void leksika() throws Exception {
        ProverkaPotoka.main(new String[0]);
    }

    @Test
    void sintaksis() {
        ProverkaLrRazbora.main(new String[0]);
    }

    @Test
    void semantika() throws Exception {
        ProverkaSemantiki.main(new String[0]);
    }

    @Test
    void generaciya(@TempDir Path papka) throws Exception {
        ProverkaGeneracii.main(new String[]{papka.toString()});
    }
}
