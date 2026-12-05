package rapira.interfeys;

import java.io.IOException;

import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import javafx.stage.Window;

import rapira.sintaksis.LrRazbor.Shag;
import rapira.sintaksis.LrTrassa;

public final class OknoTrassy {
    private static final PseudoClass PRODUKCIYA = PseudoClass.getPseudoClass("production");

    @FXML private TableView<Shag> shagi;
    @FXML private TableColumn<Shag, Number> sostoyanie;
    @FXML private TableColumn<Shag, String> vhod;
    @FXML private TableColumn<Shag, String> deystvie;
    @FXML private TableColumn<Shag, String> pravilo;
    @FXML private TableColumn<Shag, String> perehod;
    @FXML private Label zagolovokShaga;
    @FXML private Label opisanieShaga;
    private OknoPravil oknoPravil;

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
        shagi.getSelectionModel().selectedItemProperty().addListener((svoystvo, staryyShag, novyyShag) ->
                pokazatShag(novyyShag));
    }

    private void pokazatShag(Shag shag) {
        if (oknoPravil != null && oknoPravil.otkryto()) {
            oknoPravil.vybratPravilo(shag == null ? null : shag.pravilo());
        }
        String pravilo = shag == null ? null : shag.tekstPravila();
        opisanieShaga.pseudoClassStateChanged(PRODUKCIYA, pravilo != null);
        if (shag == null) {
            zagolovokShaga.setText("Шаг разбора");
            opisanieShaga.setText("Выберите шаг в таблице.");
            return;
        }
        zagolovokShaga.setText(switch (shag.deystvie()) {
            case SDVIG -> "Сдвиг в состояние " + shag.perehod();
            case SVERTKA -> "Свёртка по правилу " + shag.pravilo();
            case DOPUSK -> "Допуск";
            case OSHIBKA -> "Синтаксическая ошибка";
        });
        opisanieShaga.setText(switch (shag.deystvie()) {
            case SDVIG -> "Считан токен «" + shag.vhod().vid().terminal() + "».";
            case SVERTKA -> pravilo;
            case DOPUSK -> "Синтаксических ошибок нет.";
            case OSHIBKA -> "Разбор остановлен. Состояние %d, входной токен «%s»."
                    .formatted(shag.sostoyanie(), shag.vhod().vid().terminal());
        });
    }

    @FXML
    private void pokazatPravila() {
        Window vladelec = shagi.getScene().getWindow();
        try {
            if (oknoPravil == null) {
                oknoPravil = OknoPravil.sozdat(vladelec);
            }
            Shag vybrannyy = shagi.getSelectionModel().getSelectedItem();
            oknoPravil.pokazat(vybrannyy == null ? null : vybrannyy.pravilo());
        } catch (IOException e) {
            Alert dialog = new Alert(Alert.AlertType.ERROR, "Не удалось открыть список правил грамматики.");
            dialog.initOwner(vladelec);
            dialog.setHeaderText(null);
            dialog.show();
        }
    }

    static Stage sozdat(Window vladelec, LrTrassa trassa) throws IOException {
        FXMLLoader zagruzchik = new FXMLLoader(OknoTrassy.class.getResource("okno-trassy.fxml"));
        Stage okno = new Stage();
        okno.initOwner(vladelec);
        okno.setMinWidth(560);
        okno.setMinHeight(300);
        okno.setTitle(trassa.zagolovok());
        okno.setScene(new Scene(zagruzchik.load()));
        OknoTrassy upravlenie = zagruzchik.getController();
        upravlenie.shagi.setItems(FXCollections.observableList(trassa.shagi()));
        return okno;
    }
}
