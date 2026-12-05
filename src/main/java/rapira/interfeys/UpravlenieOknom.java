package rapira.interfeys;

import rapira.lexika.Leksema;
import rapira.lexika.PotokLeksem;
import rapira.lexika.TablicyRazbora;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.css.PseudoClass;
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
import javafx.scene.layout.HBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import rapira.sintaksis.LrRazbor;
import rapira.sintaksis.LrTrassa;
import rapira.sintaksis.Derevo;
import rapira.semantika.SemanticheskiyAnaliz;
import rapira.generaciya.EksportBaytkoda;

public final class UpravlenieOknom {
    @FXML private Button otkryt;
    @FXML private Button sohranitFayl;
    @FXML private Button proveritLeksiku;
    @FXML private Button proveritSintaksis;
    @FXML private Button proveritSemantiku;
    @FXML private Button sgenerirovatBaytkod;
    @FXML private Button hodRazbora;
    @FXML private ListView<Path> gotovyeTesty;
    @FXML private ListView<Path> granichnyeTesty;
    @FXML private ListView<Path> oshibkiLeksiki;
    @FXML private ListView<Path> oshibkiGrammatiki;
    @FXML private ListView<Path> testySemantiki;
    @FXML private TextArea ishodnyyKod;
    @FXML private SplitPane rezultaty;
    @FXML private VBox panelKoda;
    @FXML private Label fayl;
    @FXML private Label sostoyanie;
    @FXML private HBox panelItoga;
    @FXML private Label uspeshnayaProverka;
    @FXML private VBox panelDiagnostiki;
    @FXML private Label tipOshibki;
    @FXML private Button mestoOshibki;
    @FXML private Label opisanieOshibki;
    @FXML private Label ozhidanie;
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
    private final SemanticheskiyAnaliz semanticheskiyAnaliz = new SemanticheskiyAnaliz();
    private TablicyRazbora rezultatLeksiki;
    private Derevo.Programma derevo;
    private Stage oknoTrassy;
    private boolean sintaksisProveren;
    private boolean semantikaProverena;
    private String rezultatProverki;
    private DiagnostikaRazbora diagnostikaRazbora;
    private boolean zanyato;
    private IshodnyyFayl otkrytyyFayl;
    private String sohranennyyKod;
    private String zagruzhennyyKod;
    private List<ListView<Path>> spiskiTestov;

    @FXML
    private void initialize() {
        hodRazbora.managedProperty().bind(hodRazbora.visibleProperty());
        proveritLeksiku.managedProperty().bind(proveritLeksiku.visibleProperty());
        proveritSemantiku.managedProperty().bind(proveritSemantiku.visibleProperty());
        sgenerirovatBaytkod.managedProperty().bind(sgenerirovatBaytkod.visibleProperty());
        rezultaty.managedProperty().bind(rezultaty.visibleProperty());
        panelDiagnostiki.managedProperty().bind(panelDiagnostiki.visibleProperty());
        uspeshnayaProverka.managedProperty().bind(uspeshnayaProverka.visibleProperty());
        sostoyanie.visibleProperty().bind(sostoyanie.textProperty().isNotEmpty());
        sostoyanie.managedProperty().bind(sostoyanie.visibleProperty());
        sostoyanie.textProperty().addListener((svoystvo, staryyTekst, novyyTekst) -> uspeshnayaProverka.setVisible(false));
        panelDiagnostiki.visibleProperty().addListener((svoystvo, byloVidno, vidno) ->
                panelItoga.pseudoClassStateChanged(PseudoClass.getPseudoClass("analysis-error"), vidno));
        uspeshnayaProverka.visibleProperty().addListener((svoystvo, byloVidno, vidno) ->
                panelItoga.pseudoClassStateChanged(PseudoClass.getPseudoClass("analysis-success"), vidno));
        ozhidanie.visibleProperty().bind(ozhidanie.textProperty().isNotEmpty());
        ozhidanie.managedProperty().bind(ozhidanie.visibleProperty());
        mestoOshibki.disableProperty().bind(otkryt.disableProperty());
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
        Path papkaTestov = Path.of("primery").toAbsolutePath().normalize();
        spiskiTestov = List.of(gotovyeTesty, granichnyeTesty, oshibkiLeksiki, oshibkiGrammatiki, testySemantiki);
        nastroitSpisokTestov(gotovyeTesty, papkaTestov);
        nastroitSpisokTestov(granichnyeTesty, papkaTestov.resolve("granicy"));
        nastroitSpisokTestov(oshibkiLeksiki, papkaTestov.resolve("oshibki/leksika"));
        nastroitSpisokTestov(oshibkiGrammatiki, papkaTestov.resolve("oshibki/grammatika"));
        nastroitSpisokTestov(testySemantiki, papkaTestov.resolve("semantika"));
        ishodnyyKod.textProperty().addListener((svoystvo, staryyKod, novyyKod) -> {
            zagruzhennyyKod = null;
            obnovitKnopkuSohraneniya();
            if (rezultatLeksiki != null) {
                ochistitTablicy();
                obnovitKnopkiAnaliza();
                sostoyanie.setText("Исходный код изменён. Повторите лексическую проверку.");
            }
        });
    }

    private void nastroitSpisokTestov(ListView<Path> testy, Path papka) {
        testy.setCellFactory(spisok -> new ListCell<>() {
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
        zagruzitTesty(testy, papka);
        testy.getSelectionModel().selectedItemProperty().addListener((svoystvo, staryy, put) -> {
            if (!zanyato && put != null && (otkrytyyFayl == null || !put.equals(otkrytyyFayl.put()))) {
                zagruzitFayl(put);
            }
        });
    }

    private static <T> void chislovoyStolbec(TableColumn<T, Number> stolbec, ToIntFunction<T> znachenie) {
        stolbec.setCellValueFactory(kletka -> new ReadOnlyIntegerWrapper(znachenie.applyAsInt(kletka.getValue())));
    }

    private static void zagruzitTesty(ListView<Path> testy, Path papka) {
        try (var fayly = Files.list(papka)) {
            testy.getItems().setAll(fayly.filter(Files::isRegularFile)
                    .filter(put -> put.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".rap"))
                    .sorted()
                    .toList());
        } catch (IOException | UncheckedIOException e) {
            Label nedostupno = new Label("Не удалось загрузить тесты");
            nedostupno.setWrapText(true);
            testy.setPlaceholder(nedostupno);
        }
    }

    @FXML
    private void otkrytFayl() {
        FileChooser vybor = new FileChooser();
        vybor.setTitle("Открытие исходного файла");
        vybor.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Исходный код Рапиры", "*.rap", "*.txt"),
                new FileChooser.ExtensionFilter("Все файлы", "*.*"));
        File vybrannyy = vybor.showOpenDialog(otkryt.getScene().getWindow());
        if (vybrannyy != null) {
            zagruzitFayl(vybrannyy.toPath());
        }
    }

    void zagruzitFayl(Path put) {
        Path polnyyPut = put.toAbsolutePath().normalize();
        peredSmenoyFayla(() -> vypolnitVFone("Открытие файла…", () -> IshodnyyFayl.otkryt(polnyyPut),
                this::pokazatFayl, oshibka -> {
                    obnovitVyborTesta();
                    sostoyanie.setText(oshibka instanceof CharacterCodingException
                            ? "Не удалось прочитать файл. Сохраните исходный код в UTF-8 и откройте его снова."
                            : "Не удалось открыть файл. " + oshibka.getMessage());
                }));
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
                "Сохранить изменения в файле «" + otkrytyyFayl.put().getFileName() + "»?",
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
    private void proveritLeksiku() {
        String kod = zagruzhennyyKod == null ? ishodnyyKod.getText() : zagruzhennyyKod;
        vypolnitVFone("Проверка лексики…", () -> TablicyRazbora.sobrat(new PotokLeksem(kod)),
                this::pokazatLeksiku, oshibka -> sostoyanie.setText("Ошибка проверки лексики: " + oshibka.getMessage()));
    }

    @FXML
    private void proveritSintaksis() {
        TablicyRazbora vhod = rezultatLeksiki;
        vypolnitVFone("Проверка синтаксиса…", () -> lrRazbor.postroitDerevo(vhod.leksemy(), vhod.konecVvoda()),
                this::pokazatSintaksis, oshibka -> sostoyanie.setText("Ошибка проверки синтаксиса: " + oshibka.getMessage()));
    }

    @FXML
    private void proveritSemantiku() {
        Derevo.Programma programma = derevo;
        vypolnitVFone("Проверка семантики…", () -> semanticheskiyAnaliz.proverit(programma),
                this::pokazatSemantiku, oshibka -> sostoyanie.setText("Ошибка проверки семантики: " + oshibka.getMessage()));
    }

    @FXML
    private void sgenerirovatBaytkod() {
        if (zanyato || !semantikaProverena || diagnostikaRazbora != null) {
            return;
        }
        DirectoryChooser vybor = new DirectoryChooser();
        vybor.setTitle("Выберите папку для класса и листинга");
        File papka = vybor.showDialog(otkryt.getScene().getWindow());
        if (papka == null) {
            return;
        }
        sohranitBaytkod(papka.toPath());
    }

    private void sohranitBaytkod(Path papka) {
        Derevo.Programma programma = derevo;
        vypolnitVFone("Генерация байткода…", () -> EksportBaytkoda.sohranit(programma, papka), rezultat -> {
            sostoyanie.setText("Класс и листинг сохранены в папке " + rezultat.klass().getParent());
            pokazatZagolovokProverki();
        }, oshibka -> sostoyanie.setText("Не удалось сохранить байткод. " + oshibka.getMessage()));
    }

    @FXML
    private void sohranitFayl() {
        sohranitFayl(null);
    }

    private void sohranitFayl(Runnable posleSohraneniya) {
        IshodnyyFayl fayl = otkrytyyFayl;
        String kod = ishodnyyKod.getText();
        String diagnostika = rezultatLeksiki == null ? "Проверьте лексику." : rezultatProverki;
        ustanovitZanyatost(true);
        sostoyanie.setText("Сохранение файла…");

        Task<IshodnyyFayl> sohranenie = new Task<>() {
            @Override
            protected IshodnyyFayl call() throws IOException {
                return fayl.sohranit(kod);
            }
        };
        sohranenie.setOnSucceeded(sobytie -> {
            otkrytyyFayl = sohranenie.getValue();
            sohranennyyKod = kod;
            sostoyanie.setText("Сохранено: " + fayl.put().getFileName()
                    + (diagnostika.isEmpty() ? "" : " · " + diagnostika));
            pokazatZagolovokProverki();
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

    private <T> void vypolnitVFone(String status, Callable<T> deystvie, Consumer<T> gotov,
                                  Consumer<Throwable> priOshibke) {
        ustanovitZanyatost(true);
        sostoyanie.setText(status);

        Task<T> zadacha = new Task<>() {
            @Override
            protected T call() throws Exception {
                return deystvie.call();
            }
        };
        zadacha.setOnSucceeded(sobytie -> {
            gotov.accept(zadacha.getValue());
            ustanovitZanyatost(false);
        });
        zadacha.setOnFailed(sobytie -> {
            priOshibke.accept(zadacha.getException());
            ustanovitZanyatost(false);
        });
        zapustitVFone(zadacha);
    }

    private void pokazatFayl(IshodnyyFayl.Prochitannyy prochitannyy) {
        ochistitTablicy();
        String kod = prochitannyy.kod().replace("\r\n", "\n").replace('\r', '\n');
        ishodnyyKod.setText(kod);
        sohranennyyKod = ishodnyyKod.getText();
        // Лексер должен увидеть символы, которые JavaFX удаляет из поля редактора.
        zagruzhennyyKod = kod.equals(sohranennyyKod) ? null : kod;
        otkrytyyFayl = prochitannyy.fayl();
        fayl.setText(otkrytyyFayl.put().getFileName().toString());
        obnovitVyborTesta();
        ishodnyyKod.positionCaret(0);
        if (!rezultaty.getItems().contains(panelKoda)) {
            rezultaty.getItems().add(0, panelKoda);
            rezultaty.setDividerPositions(0.36);
        }
        sostoyanie.setText("Начните с лексической проверки.");
        rezultaty.setVisible(true);
    }

    private void pokazatLeksiku(TablicyRazbora rezultat) {
        rezultatLeksiki = rezultat;
        leksemy.setItems(FXCollections.observableList(rezultat.leksemy()));
        identifikatory.setItems(FXCollections.observableArrayList(rezultat.identifikatory()));
        konstanty.setItems(FXCollections.observableArrayList(rezultat.konstanty()));
        if (rezultat.oshibka() == null) {
            skrytDiagnostiku();
            rezultatProverki = "Лексических ошибок нет. Можно проверить синтаксис.";
        } else {
            pokazatDiagnostiku(DiagnostikaRazbora.izLeksiki(rezultat.oshibka()));
            rezultatProverki = "";
        }
        pokazatItogProverki();
    }

    private void pokazatSintaksis(LrRazbor.Rezultat rezultat) {
        sintaksisProveren = true;
        derevo = rezultat.programma();
        if (rezultat.oshibka() == null) {
            rezultatProverki = "Можно проверить семантику.";
        } else {
            pokazatDiagnostiku(DiagnostikaRazbora.izSintaksisa(rezultat.oshibka()));
            rezultatProverki = "";
        }
        pokazatItogProverki();
    }

    private void pokazatSemantiku(SemanticheskiyAnaliz.Oshibka oshibka) {
        semantikaProverena = true;
        if (oshibka == null) {
            rezultatProverki = "Лексем: " + rezultatLeksiki.leksemy().size()
                    + " · Идентификаторов: " + rezultatLeksiki.identifikatory().size()
                    + " · Констант: " + rezultatLeksiki.konstanty().size();
        } else {
            pokazatDiagnostiku(DiagnostikaRazbora.izSemantiki(oshibka));
            rezultatProverki = "";
        }
        pokazatItogProverki();
    }

    private static void zapustitVFone(Task<?> zadacha) {
        Thread potok = new Thread(zadacha, "rapira-fayl");
        potok.setDaemon(true);
        potok.start();
    }

    private void pokazatDiagnostiku(DiagnostikaRazbora diagnostika) {
        diagnostikaRazbora = diagnostika;
        tipOshibki.setText(diagnostika.zagolovok());
        mestoOshibki.setText("Строка %d, столбец %d →".formatted(diagnostika.stroka(), diagnostika.stolbec()));
        opisanieOshibki.setText(diagnostika.soobshchenie());
        ozhidanie.setText(diagnostika.ozhidanie());
        panelDiagnostiki.setVisible(true);
    }

    @FXML
    private void pereytiKOshibke() {
        var stroki = ishodnyyKod.getParagraphs();
        int indeksStroki = diagnostikaRazbora.stroka() - 1;
        int poziciya = 0;
        for (int i = 0; i < indeksStroki; i++) {
            poziciya += stroki.get(i).length() + 1;
        }
        ishodnyyKod.positionCaret(poziciya + diagnostikaRazbora.stolbec() - 1);
        ishodnyyKod.requestFocus();
    }

    private void skrytDiagnostiku() {
        diagnostikaRazbora = null;
        panelDiagnostiki.setVisible(false);
    }

    private void pokazatItogProverki() {
        sostoyanie.setText(rezultatProverki);
        pokazatZagolovokProverki();
    }

    private void pokazatZagolovokProverki() {
        uspeshnayaProverka.setText(semantikaProverena ? "Семантических ошибок нет" : "Синтаксических ошибок нет");
        uspeshnayaProverka.setVisible(sintaksisProveren && diagnostikaRazbora == null);
    }

    private void ochistitTablicy() {
        rezultatLeksiki = null;
        derevo = null;
        sintaksisProveren = false;
        semantikaProverena = false;
        skrytDiagnostiku();
        zakrytTrassu();
        leksemy.setItems(FXCollections.observableArrayList());
        identifikatory.setItems(FXCollections.observableArrayList());
        konstanty.setItems(FXCollections.observableArrayList());
    }

    private void ustanovitZanyatost(boolean zanyato) {
        this.zanyato = zanyato;
        obnovitKnopkiAnaliza();
        obnovitKnopkuSohraneniya();
        ishodnyyKod.setEditable(!zanyato);
        spiskiTestov.forEach(testy -> testy.setDisable(zanyato));
        otkryt.setDisable(zanyato);
    }

    private void obnovitVyborTesta() {
        spiskiTestov.forEach(this::obnovitVyborTesta);
    }

    private void obnovitVyborTesta(ListView<Path> testy) {
        var vybor = testy.getSelectionModel();
        int indeks = otkrytyyFayl == null ? -1 : testy.getItems().indexOf(otkrytyyFayl.put());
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

        TablicyRazbora vhod = rezultatLeksiki;
        ustanovitZanyatost(true);
        sostoyanie.setText("Построение хода LR-разбора…");
        Task<LrTrassa> zadacha = new Task<>() {
            @Override
            protected LrTrassa call() {
                LrTrassa trassa = new LrTrassa();
                lrRazbor.razobrat(vhod.leksemy(), vhod.konecVvoda(), trassa);
                return trassa;
            }
        };
        zadacha.setOnSucceeded(sobytie -> {
            pokazatItogProverki();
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

    private void obnovitKnopkiAnaliza() {
        boolean leksikaProydena = rezultatLeksiki != null && rezultatLeksiki.konecVvoda() != null;
        proveritLeksiku.setVisible(!leksikaProydena);
        proveritLeksiku.setDisable(zanyato || otkrytyyFayl == null);
        proveritSintaksis.setDisable(zanyato || !leksikaProydena || sintaksisProveren);
        proveritSemantiku.setVisible(derevo != null);
        proveritSemantiku.setDisable(zanyato || derevo == null || semantikaProverena);
        sgenerirovatBaytkod.setVisible(semantikaProverena && diagnostikaRazbora == null);
        sgenerirovatBaytkod.setDisable(zanyato);
        hodRazbora.setVisible(sintaksisProveren);
        hodRazbora.setDisable(zanyato);
    }

    private void zakrytTrassu() {
        if (oknoTrassy != null) {
            oknoTrassy.hide();
        }
    }

}
