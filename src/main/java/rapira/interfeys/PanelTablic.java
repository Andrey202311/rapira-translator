package rapira.interfeys;

import java.util.function.ToIntFunction;

import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import rapira.lexika.Leksema;
import rapira.lexika.TablicyRazbora;

public final class PanelTablic {
    @FXML private TabPane vkladki;
    @FXML private TableView<Leksema> leksemy;
    @FXML private TableColumn<Leksema, Number> stroka;
    @FXML private TableColumn<Leksema, Number> stolbec;
    @FXML private TableColumn<Leksema, String> terminal;
    @FXML private TableColumn<Leksema, String> tekst;
    @FXML private TableView<TablicyRazbora.Imya> identifikatory;
    @FXML private TableColumn<TablicyRazbora.Imya, String> imya;
    @FXML private TableColumn<TablicyRazbora.Imya, Number> pervayaStroka;
    @FXML private TableColumn<TablicyRazbora.Imya, Number> pervyyStolbec;
    @FXML private TableColumn<TablicyRazbora.Imya, Number> vhozhdeniya;
    @FXML private TableView<TablicyRazbora.Konstanta> konstanty;
    @FXML private TableColumn<TablicyRazbora.Konstanta, Number> znachenie;
    @FXML private TableColumn<TablicyRazbora.Konstanta, String> zapisKonstanty;
    @FXML private TableColumn<TablicyRazbora.Konstanta, Number> povtoryKonstanty;

    @FXML
    private void initialize() {
        chislovoyStolbec(stroka, Leksema::stroka);
        chislovoyStolbec(stolbec, Leksema::stolbec);
        terminal.setCellValueFactory(kletka -> new ReadOnlyStringWrapper(kletka.getValue().vid().terminal()));
        tekst.setCellValueFactory(kletka -> new ReadOnlyStringWrapper(kletka.getValue().tekst()));
        imya.setCellValueFactory(kletka -> new ReadOnlyStringWrapper(kletka.getValue().pervoe().tekst()));
        chislovoyStolbec(pervayaStroka, zapis -> zapis.pervoe().stroka());
        chislovoyStolbec(pervyyStolbec, zapis -> zapis.pervoe().stolbec());
        chislovoyStolbec(vhozhdeniya, TablicyRazbora.Imya::vhozhdeniya);
        chislovoyStolbec(znachenie, TablicyRazbora.Konstanta::znachenie);
        zapisKonstanty.setCellValueFactory(kletka -> new ReadOnlyStringWrapper(kletka.getValue().pervaya().tekst()));
        chislovoyStolbec(povtoryKonstanty, TablicyRazbora.Konstanta::vhozhdeniya);
    }

    void pokazat(TablicyRazbora rezultat) {
        leksemy.setItems(FXCollections.observableList(rezultat.leksemy()));
        identifikatory.setItems(FXCollections.observableArrayList(rezultat.identifikatory()));
        konstanty.setItems(FXCollections.observableArrayList(rezultat.konstanty()));
    }

    void ochistit() {
        vkladki.getSelectionModel().selectFirst();
        leksemy.setItems(FXCollections.observableArrayList());
        identifikatory.setItems(FXCollections.observableArrayList());
        konstanty.setItems(FXCollections.observableArrayList());
    }

    private static <T> void chislovoyStolbec(TableColumn<T, Number> stolbec, ToIntFunction<T> znachenie) {
        stolbec.setCellValueFactory(kletka -> new ReadOnlyIntegerWrapper(znachenie.applyAsInt(kletka.getValue())));
    }
}
