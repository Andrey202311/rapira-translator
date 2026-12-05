package rapira.lexika;

import java.io.IOException;
import java.util.List;

import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import javafx.stage.Window;

import rapira.sintaksis.LrRazbor.Shag;

public final class OknoTrassy {
    @FXML private TableView<Shag> shagi;
    @FXML private TableColumn<Shag, Number> sostoyanie;
    @FXML private TableColumn<Shag, String> vhod;
    @FXML private TableColumn<Shag, String> deystvie;
    @FXML private TableColumn<Shag, String> pravilo;
    @FXML private TableColumn<Shag, String> perehod;

    @FXML
    private void initialize() {
        sostoyanie.setCellValueFactory(yacheyka -> new ReadOnlyIntegerWrapper(yacheyka.getValue().sostoyanie()));
        vhod.setCellValueFactory(yacheyka -> new ReadOnlyStringWrapper(yacheyka.getValue().vhod().vid().terminal()));
        deystvie.setCellValueFactory(yacheyka -> new ReadOnlyStringWrapper(yacheyka.getValue().deystvie().opisanie()));
        pravilo.setCellValueFactory(yacheyka -> new ReadOnlyStringWrapper(yacheyka.getValue().pravilo()));
        perehod.setCellValueFactory(yacheyka -> {
            int cel = yacheyka.getValue().perehod();
            return new ReadOnlyStringWrapper(cel < 0 ? "" : Integer.toString(cel));
        });
    }

    static Stage sozdat(Window vladelec, List<Shag> shagi) throws IOException {
        FXMLLoader zagruzchik = new FXMLLoader(OknoTrassy.class.getResource("okno-trassy.fxml"));
        Stage okno = new Stage();
        okno.initOwner(vladelec);
        okno.setTitle("Ход LR-разбора");
        okno.setScene(new Scene(zagruzchik.load()));
        OknoTrassy upravlenie = zagruzchik.getController();
        upravlenie.shagi.setItems(FXCollections.observableList(shagi));
        return okno;
    }
}
