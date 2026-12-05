package rapira.lexika;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.function.ToIntFunction;

import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;

public final class UpravlenieOknom {
    @FXML private Button otkryt;
    @FXML private Label fayl;
    @FXML private Label sostoyanie;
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
    }

    private static <T> void chislovoyStolbec(TableColumn<T, Number> stolbec, ToIntFunction<T> znachenie) {
        stolbec.setCellValueFactory(kletka -> new ReadOnlyIntegerWrapper(znachenie.applyAsInt(kletka.getValue())));
    }

    @FXML
    private void otkrytFayl() {
        FileChooser vybor = new FileChooser();
        vybor.setTitle("Открыть исходный файл");
        vybor.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Рапира и текстовые файлы", "*.rap", "*.txt"),
                new FileChooser.ExtensionFilter("Все файлы", "*.*"));
        File vybrannyy = vybor.showOpenDialog(otkryt.getScene().getWindow());
        if (vybrannyy != null) {
            razobratFayl(vybrannyy.toPath());
        }
    }

    void razobratFayl(Path put) {
        fayl.setText(put.getFileName().toString());
        otkryt.setDisable(true);
        leksemy.setItems(FXCollections.observableArrayList());
        identifikatory.setItems(FXCollections.observableArrayList());
        sostoyanie.setText("Анализ файла…");

        Task<TablicyRazbora> analiz = new Task<>() {
            @Override
            protected TablicyRazbora call() throws Exception {
                return TablicyRazbora.izFayla(put);
            }
        };
        analiz.setOnSucceeded(sobytie -> {
            TablicyRazbora rezultat = analiz.getValue();
            zapolnitTablicy(rezultat.leksemy(), rezultat.identifikatory());
            sostoyanie.setText(rezultat.oshibka() == null
                    ? "Лексем: " + rezultat.leksemy().size()
                            + " · Идентификаторов: " + rezultat.identifikatory().size()
                    : rezultat.oshibka());
            otkryt.setDisable(false);
        });
        analiz.setOnFailed(sobytie -> {
            sostoyanie.setText("Ошибка чтения файла: " + analiz.getException().getMessage());
            otkryt.setDisable(false);
        });

        Thread potok = new Thread(analiz, "analiz-rapiry");
        potok.setDaemon(true);
        potok.start();
    }

    private void zapolnitTablicy(List<Leksema> vseLeksemy, List<TablicyRazbora.Imya> imena) {
        leksemy.setItems(FXCollections.observableList(vseLeksemy));
        identifikatory.setItems(FXCollections.observableArrayList(imena));
    }
}
