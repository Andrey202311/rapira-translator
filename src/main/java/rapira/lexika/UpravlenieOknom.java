package rapira.lexika;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.function.ToIntFunction;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Tooltip;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import rapira.sintaksis.LrRazbor;

public final class UpravlenieOknom {
    @FXML private Button otkryt;
    @FXML private Button sohranitFayl;
    @FXML private Button proveritKod;
    @FXML private Button hodRazbora;
    @FXML private ListView<Path> gotovyeTesty;
    @FXML private Label netTestov;
    @FXML private TextArea ishodnyyKod;
    @FXML private SplitPane rezultaty;
    @FXML private VBox panelKoda;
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
    @FXML private TableView<TablicyRazbora.Konstanta> konstanty;
    @FXML private TableColumn<TablicyRazbora.Konstanta, Number> znachenie;
    @FXML private TableColumn<TablicyRazbora.Konstanta, String> zapisKonstanty;
    @FXML private TableColumn<TablicyRazbora.Konstanta, Number> povtoryKonstanty;

    private final LrRazbor lrRazbor = new LrRazbor();
    private TablicyRazbora vhodDlyaTrassy;
    private Stage oknoTrassy;
    private boolean rezultatyAktualny;
    private String rezultatProverki;
    private boolean zanyato;
    private Path otkrytyyFayl;
    private String sohranennyyKod;

    @FXML
    private void initialize() {
        hodRazbora.managedProperty().bind(hodRazbora.visibleProperty());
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
        gotovyeTesty.setCellFactory(spisok -> new ListCell<>() {
            private final Tooltip podskazka = new Tooltip();

            @Override
            protected void updateItem(Path put, boolean pustaya) {
                super.updateItem(put, pustaya);
                String imyaFayla = pustaya || put == null ? null : put.getFileName().toString();
                setText(imyaFayla);
                podskazka.setText(imyaFayla);
                setTooltip(imyaFayla == null ? null : podskazka);
            }
        });
        ishodnyyKod.textProperty().addListener((svoystvo, staryyKod, novyyKod) -> {
            obnovitKnopkuSohraneniya();
            if (rezultatyAktualny) {
                ochistitTablicy();
                sostoyanie.setText("Код изменён. Нажмите «Проверить код».");
            }
        });
        obnovitGotovyeTesty();
        gotovyeTesty.getSelectionModel().selectedItemProperty().addListener((svoystvo, staryy, put) -> {
            if (!zanyato && put != null && !put.equals(otkrytyyFayl)) {
                razobratFayl(put);
            }
        });
    }

    private static <T> void chislovoyStolbec(TableColumn<T, Number> stolbec, ToIntFunction<T> znachenie) {
        stolbec.setCellValueFactory(kletka -> new ReadOnlyIntegerWrapper(znachenie.applyAsInt(kletka.getValue())));
    }

    private void obnovitGotovyeTesty() {
        try (var fayly = Files.list(Path.of("primery"))) {
            gotovyeTesty.getItems().setAll(fayly.filter(Files::isRegularFile)
                    .filter(put -> put.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".rap"))
                    .sorted()
                    .toList());
        } catch (IOException | UncheckedIOException e) {
            netTestov.setText("Папка primery недоступна");
        }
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
        peredSmenoyFayla(() -> zapustitAnaliz(() -> PotokLeksem.prochitatFayl(put), put));
    }

    void zakrytOkno() {
        peredSmenoyFayla(() -> otkryt.getScene().getWindow().hide());
    }

    private void peredSmenoyFayla(Runnable deystvie) {
        if (zanyato) {
            return;
        }
        if (!estNesohranennyePravki()) {
            deystvie.run();
            return;
        }

        ButtonType sohranit = new ButtonType("Сохранить", ButtonBar.ButtonData.YES);
        ButtonType propustit = new ButtonType("Не сохранять", ButtonBar.ButtonData.NO);
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION,
                "Сохранить изменения в «" + otkrytyyFayl.getFileName() + "»?",
                sohranit, propustit, ButtonType.CANCEL);
        dialog.setTitle("Несохранённые изменения");
        dialog.setHeaderText(null);
        dialog.initOwner(otkryt.getScene().getWindow());
        ButtonType otvet = dialog.showAndWait().orElse(ButtonType.CANCEL);
        if (otvet == sohranit) {
            sohranitFayl(deystvie);
        } else if (otvet == propustit) {
            deystvie.run();
        } else {
            // Обновляем выбор после завершения текущего события ListView.
            Platform.runLater(this::obnovitVyborTesta);
        }
    }

    @FXML
    private void proveritKod() {
        String kod = ishodnyyKod.getText();
        zapustitAnaliz(() -> kod, null);
    }

    @FXML
    private void sohranitFayl() {
        sohranitFayl(null);
    }

    private void sohranitFayl(Runnable posleSohraneniya) {
        Path put = otkrytyyFayl;
        String kod = ishodnyyKod.getText();
        String diagnostika = rezultatyAktualny ? rezultatProverki : "Нажмите «Проверить код».";
        ustanovitZanyatost(true);
        sostoyanie.setText("Сохранение файла…");

        Task<Void> sohranenie = new Task<>() {
            @Override
            protected Void call() throws IOException {
                zapisatFayl(put, kod);
                return null;
            }
        };
        sohranenie.setOnSucceeded(sobytie -> {
            sohranennyyKod = kod;
            sostoyanie.setText("Сохранено: " + put.getFileName() + " · " + diagnostika);
            ustanovitZanyatost(false);
            if (posleSohraneniya != null) {
                posleSohraneniya.run();
            }
        });
        sohranenie.setOnFailed(sobytie -> {
            sostoyanie.setText("Ошибка сохранения: " + sohranenie.getException().getMessage());
            obnovitVyborTesta();
            ustanovitZanyatost(false);
        });
        zapustitVFone(sohranenie);
    }

    private static void zapisatFayl(Path put, String kod) throws IOException {
        Path fayl = put.toRealPath();
        Path vremennyy = Files.createTempFile(fayl.getParent(), ".rapira-", ".tmp");
        try {
            Files.writeString(vremennyy, kod);
            try {
                Files.move(vremennyy, fayl, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(vremennyy, fayl, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(vremennyy);
        }
    }

    private void zapustitAnaliz(Callable<String> ishodnik, Path novyyFayl) {
        boolean otkrytieFayla = novyyFayl != null;
        ustanovitZanyatost(true);
        sostoyanie.setText(otkrytieFayla ? "Открытие файла…" : "Проверка кода…");

        Task<RezultatFayla> analiz = new Task<>() {
            @Override
            protected RezultatFayla call() throws Exception {
                String kod = ishodnik.call();
                TablicyRazbora tablicy = TablicyRazbora.sobrat(new PotokLeksem(kod));
                LrRazbor.Oshibka oshibka = tablicy.konecVvoda() == null
                        ? null : lrRazbor.razobrat(tablicy.leksemy(), tablicy.konecVvoda());
                return new RezultatFayla(kod, tablicy, oshibka);
            }
        };
        analiz.setOnSucceeded(sobytie -> {
            RezultatFayla rezultatFayla = analiz.getValue();
            if (otkrytieFayla) {
                rezultatyAktualny = false;
                // TextArea отображает LF. Сохраняем границы строк из файлов с CR и CRLF.
                ishodnyyKod.setText(rezultatFayla.kod().replace("\r\n", "\n").replace('\r', '\n'));
                otkrytyyFayl = novyyFayl;
                fayl.setText(novyyFayl.getFileName().toString());
                obnovitVyborTesta();
                sohranennyyKod = ishodnyyKod.getText();
                ishodnyyKod.positionCaret(0);
                if (!rezultaty.getItems().contains(panelKoda)) {
                    rezultaty.getItems().add(0, panelKoda);
                    rezultaty.setDividerPositions(0.36);
                }
            }
            zakrytTrassu();
            TablicyRazbora rezultat = rezultatFayla.tablicy();
            vhodDlyaTrassy = rezultat.konecVvoda() == null ? null : rezultat;
            leksemy.setItems(FXCollections.observableList(rezultat.leksemy()));
            identifikatory.setItems(FXCollections.observableArrayList(rezultat.identifikatory()));
            konstanty.setItems(FXCollections.observableArrayList(rezultat.konstanty()));
            rezultatProverki = rezultat.oshibka() == null
                    ? "Лексем: " + rezultat.leksemy().size()
                            + " · Идентификаторов: " + rezultat.identifikatory().size()
                            + " · Констант: " + rezultat.konstanty().size()
                            + " · Синтаксис: ошибок нет"
                    : rezultat.oshibka();
            if (rezultatFayla.oshibkaSintaksisa() != null) {
                rezultatProverki = rezultatFayla.oshibkaSintaksisa().soobshchenie();
            }
            sostoyanie.setText(rezultatProverki);
            rezultatyAktualny = true;
            ustanovitZanyatost(false);
        });
        analiz.setOnFailed(sobytie -> {
            if (otkrytieFayla) {
                obnovitVyborTesta();
            }
            String prichina = otkrytieFayla ? "Ошибка открытия файла: " : "Ошибка проверки кода: ";
            sostoyanie.setText(prichina + analiz.getException().getMessage());
            ustanovitZanyatost(false);
        });

        zapustitVFone(analiz);
    }

    private static void zapustitVFone(Task<?> zadacha) {
        Thread potok = new Thread(zadacha, "rapira-fayl");
        potok.setDaemon(true);
        potok.start();
    }

    private void ochistitTablicy() {
        rezultatyAktualny = false;
        vhodDlyaTrassy = null;
        obnovitKnopkuTrassy();
        zakrytTrassu();
        leksemy.setItems(FXCollections.observableArrayList());
        identifikatory.setItems(FXCollections.observableArrayList());
        konstanty.setItems(FXCollections.observableArrayList());
    }

    private void ustanovitZanyatost(boolean zanyato) {
        this.zanyato = zanyato;
        obnovitKnopkuTrassy();
        obnovitKnopkuSohraneniya();
        proveritKod.setDisable(zanyato);
        ishodnyyKod.setEditable(!zanyato);
        gotovyeTesty.setDisable(zanyato);
        otkryt.setDisable(zanyato);
    }

    private void obnovitVyborTesta() {
        var vybor = gotovyeTesty.getSelectionModel();
        int indeks = gotovyeTesty.getItems().indexOf(otkrytyyFayl);
        if (indeks >= 0) {
            vybor.select(indeks);
        } else {
            vybor.clearSelection();
        }
    }

    private void obnovitKnopkuSohraneniya() {
        sohranitFayl.setDisable(zanyato || !estNesohranennyePravki());
    }

    private boolean estNesohranennyePravki() {
        return otkrytyyFayl != null && !ishodnyyKod.getText().equals(sohranennyyKod);
    }

    @FXML
    private void pokazatHodRazbora() {
        if (oknoTrassy != null) {
            oknoTrassy.toFront();
            return;
        }

        TablicyRazbora vhod = vhodDlyaTrassy;
        ustanovitZanyatost(true);
        sostoyanie.setText("Построение хода LR-разбора…");
        Task<List<LrRazbor.Shag>> zadacha = new Task<>() {
            @Override
            protected List<LrRazbor.Shag> call() {
                List<LrRazbor.Shag> shagi = new ArrayList<>();
                lrRazbor.razobrat(vhod.leksemy(), vhod.konecVvoda(), shagi::add);
                return shagi;
            }
        };
        zadacha.setOnSucceeded(sobytie -> {
            sostoyanie.setText(rezultatProverki);
            try {
                oknoTrassy = OknoTrassy.sozdat(otkryt.getScene().getWindow(), zadacha.getValue());
                oknoTrassy.setOnHidden(skrytie -> oknoTrassy = null);
                oknoTrassy.show();
            } catch (IOException e) {
                sostoyanie.setText("Ошибка открытия хода LR-разбора: " + e.getMessage());
            }
            ustanovitZanyatost(false);
        });
        zadacha.setOnFailed(sobytie -> {
            sostoyanie.setText("Ошибка построения хода LR-разбора: " + zadacha.getException().getMessage());
            ustanovitZanyatost(false);
        });
        zapustitVFone(zadacha);
    }

    private void obnovitKnopkuTrassy() {
        hodRazbora.setVisible(vhodDlyaTrassy != null);
        hodRazbora.setDisable(zanyato);
    }

    private void zakrytTrassu() {
        if (oknoTrassy != null) {
            oknoTrassy.hide();
        }
    }

    private record RezultatFayla(String kod, TablicyRazbora tablicy, LrRazbor.Oshibka oshibkaSintaksisa) {
    }
}
