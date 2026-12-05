package rapira.interfeys;

import java.io.IOException;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;

import rapira.sintaksis.LrRazbor;
import rapira.sintaksis.LrRazbor.Produkciya;

public final class OknoPravil {
    @FXML private TableView<Produkciya> pravila;
    @FXML private TableColumn<Produkciya, String> nomer;
    @FXML private TableColumn<Produkciya, String> zapis;
    private Stage okno;

    @FXML
    private void initialize() {
        nomer.setCellValueFactory(yacheyka -> new ReadOnlyStringWrapper(yacheyka.getValue().nomer()));
        zapis.setCellValueFactory(yacheyka -> new ReadOnlyStringWrapper(yacheyka.getValue().tekst()));
        pravila.setItems(FXCollections.observableList(LrRazbor.pravilaGrammatiki()));
    }

    static OknoPravil sozdat(Window vladelec) throws IOException {
        FXMLLoader zagruzchik = new FXMLLoader(OknoPravil.class.getResource("okno-pravil.fxml"));
        Scene scena = new Scene(zagruzchik.load());
        OknoPravil upravlenie = zagruzchik.getController();
        Stage okno = new Stage();
        okno.initOwner(vladelec);
        okno.setTitle("Правила грамматики");
        okno.setMinWidth(550);
        okno.setMinHeight(260);
        okno.setScene(scena);
        okno.setOnShown(sobytie -> {
            raspolozhitRyadom(okno, vladelec);
            okno.setOnShown(null);
        });
        upravlenie.okno = okno;
        return upravlenie;
    }

    boolean otkryto() {
        return okno.isShowing();
    }

    void pokazat(String nomerPravila) {
        okno.show();
        vybratPravilo(nomerPravila);
        okno.toFront();
    }

    void vybratPravilo(String nomerPravila) {
        if (nomerPravila != null) {
            for (int i = 0; i < pravila.getItems().size(); i++) {
                if (pravila.getItems().get(i).nomer().equals(nomerPravila)) {
                    pravila.getSelectionModel().select(i);
                    pravila.scrollTo(i);
                    return;
                }
            }
        }
        pravila.getSelectionModel().clearSelection();
    }

    private static void raspolozhitRyadom(Stage okno, Window vladelec) {
        var ekrany = Screen.getScreensForRectangle(vladelec.getX(), vladelec.getY(),
                vladelec.getWidth(), vladelec.getHeight());
        var granicy = (ekrany.isEmpty() ? Screen.getPrimary() : ekrany.get(0)).getVisualBounds();
        double otstup = 10;
        double mestoSprava = vladelec.getX() + vladelec.getWidth() + otstup;
        double mestoSleva = vladelec.getX() - okno.getWidth() - otstup;
        double posledniyX = Math.max(granicy.getMinX(), granicy.getMaxX() - okno.getWidth());
        if (mestoSprava <= posledniyX) {
            okno.setX(mestoSprava);
        } else if (mestoSleva >= granicy.getMinX()) {
            okno.setX(mestoSleva);
        } else {
            double vladelecX = posledniyX - vladelec.getWidth() - otstup;
            if (vladelecX >= granicy.getMinX()) {
                vladelec.setX(vladelecX);
            }
            okno.setX(posledniyX);
        }
        double posledniyY = granicy.getMaxY() - okno.getHeight();
        okno.setY(Math.max(granicy.getMinY(), Math.min(vladelec.getY(), posledniyY)));
    }
}
