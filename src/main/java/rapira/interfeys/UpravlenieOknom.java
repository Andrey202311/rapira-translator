package rapira.interfeys;

import rapira.lexika.PotokLeksem;
import rapira.lexika.TablicyRazbora;

import java.io.File;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

import javafx.application.Platform;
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
import javafx.scene.control.SplitPane;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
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
    private static final PseudoClass ETAP_PROYDEN = PseudoClass.getPseudoClass("stage-complete");

    @FXML private Button otkryt;
    @FXML private Button sohranitFayl;
    @FXML private Button proveritLeksiku;
    @FXML private Button proveritSintaksis;
    @FXML private Button proveritSemantiku;
    @FXML private Button sgenerirovatBaytkod;
    @FXML private Button hodRazbora;
    @FXML private ListView<SpisokPrimerov.Primer> spisokTestov;
    @FXML private TextArea ishodnyyKod;
    @FXML private SplitPane rezultaty;
    @FXML private VBox rabochayaOblast;
    @FXML private Label priglashenie;
    @FXML private TabPane panelTablic;
    @FXML private PanelTablic panelTablicController;
    @FXML private Label fayl;
    @FXML private Label preduprezhdenieRedaktora;
    @FXML private Label sostoyanie;
    @FXML private Button otkrytListing;
    @FXML private HBox panelItoga;
    @FXML private Label uspeshnayaProverka;
    @FXML private VBox panelDiagnostiki;
    @FXML private Label tipOshibki;
    @FXML private Button mestoOshibki;
    @FXML private Label opisanieOshibki;
    @FXML private Label ozhidanie;

    private final LrRazbor lrRazbor = new LrRazbor();
    private final SemanticheskiyAnaliz semanticheskiyAnaliz = new SemanticheskiyAnaliz();
    private final SostoyanieAnaliza analiz = new SostoyanieAnaliza();
    private Stage oknoTrassy;
    private OknoListinga oknoListinga;
    private boolean zanyato;
    private IshodnyyFayl otkrytyyFayl;
    private String sohranennyyKod;
    private String zagruzhennyyKod;
    private double dolyaRedaktora = 0.50;

    @FXML
    private void initialize() {
        hodRazbora.managedProperty().bind(hodRazbora.visibleProperty());
        rabochayaOblast.managedProperty().bind(rabochayaOblast.visibleProperty());
        priglashenie.visibleProperty().bind(rabochayaOblast.visibleProperty().not());
        priglashenie.managedProperty().bind(priglashenie.visibleProperty());
        panelDiagnostiki.managedProperty().bind(panelDiagnostiki.visibleProperty());
        uspeshnayaProverka.managedProperty().bind(uspeshnayaProverka.visibleProperty());
        sostoyanie.visibleProperty().bind(sostoyanie.textProperty().isNotEmpty());
        sostoyanie.managedProperty().bind(sostoyanie.visibleProperty());
        otkrytListing.managedProperty().bind(otkrytListing.visibleProperty());
        preduprezhdenieRedaktora.managedProperty().bind(preduprezhdenieRedaktora.visibleProperty());
        panelItoga.visibleProperty().bind(sostoyanie.visibleProperty()
                .or(panelDiagnostiki.visibleProperty()).or(uspeshnayaProverka.visibleProperty())
                .or(hodRazbora.visibleProperty()));
        panelItoga.managedProperty().bind(panelItoga.visibleProperty());
        sostoyanie.textProperty().addListener((svoystvo, staryyTekst, novyyTekst) -> uspeshnayaProverka.setVisible(false));
        panelDiagnostiki.visibleProperty().addListener((svoystvo, byloVidno, vidno) ->
                panelItoga.pseudoClassStateChanged(PseudoClass.getPseudoClass("analysis-error"), vidno));
        uspeshnayaProverka.visibleProperty().addListener((svoystvo, byloVidno, vidno) ->
                panelItoga.pseudoClassStateChanged(PseudoClass.getPseudoClass("analysis-success"), vidno));
        ozhidanie.visibleProperty().bind(ozhidanie.textProperty().isNotEmpty());
        ozhidanie.managedProperty().bind(ozhidanie.visibleProperty());
        mestoOshibki.disableProperty().bind(otkryt.disableProperty());
        nastroitSpisokTestov();
        ishodnyyKod.textProperty().addListener((svoystvo, staryyKod, novyyKod) -> {
            obnovitKnopkuSohraneniya();
            if (analiz.leksika() != null) {
                ochistitTablicy();
                obnovitKnopkiAnaliza();
                sostoyanie.setText("Исходный код изменён. Повторите лексическую проверку.");
            }
        });
    }

    private void nastroitSpisokTestov() {
        spisokTestov.setCellFactory(spisok -> new ListCell<>() {
            private final Tooltip podskazka = new Tooltip();
            private final Label gruppa = new Label();
            private final Label nazvanie = new Label();
            private final VBox stroka = new VBox(gruppa, nazvanie);

            {
                gruppa.getStyleClass().add("sidebar-section");
                gruppa.managedProperty().bind(gruppa.visibleProperty());
                nazvanie.getStyleClass().add("example-name");
                nazvanie.setMinWidth(0);
                nazvanie.setMaxWidth(Double.MAX_VALUE);
                stroka.prefWidthProperty().bind(widthProperty().subtract(8));
            }

            @Override
            protected void updateItem(SpisokPrimerov.Primer primer, boolean pustaya) {
                super.updateItem(primer, pustaya);
                if (pustaya || primer == null) {
                    setGraphic(null);
                    setTooltip(null);
                    setAccessibleText(null);
                    return;
                }
                gruppa.setText(primer.gruppa());
                gruppa.setVisible(!primer.gruppa().isEmpty());
                nazvanie.setText(primer.nazvanie());
                setAccessibleText(primer.nazvanie());
                podskazka.setText(primer.nazvanie() + "\n" + primer.put().getFileName());
                setTooltip(podskazka);
                setGraphic(stroka);
            }
        });
        spisokTestov.getItems().setAll(SpisokPrimerov.zagruzitDostupnye(SpisokPrimerov.papkaProekta()));
        spisokTestov.getSelectionModel().selectedItemProperty().addListener((svoystvo, staryy, primer) -> {
            if (!zanyato && primer != null && (otkrytyyFayl == null || !primer.put().equals(otkrytyyFayl.put()))) {
                zagruzitFayl(primer.put());
            }
        });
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

        boolean primer = otkrytyyFayl.gotovyyPrimer();
        ButtonType sohranit = new ButtonType(primer ? "Сохранить копию…" : "Сохранить", ButtonBar.ButtonData.YES);
        ButtonType propustit = new ButtonType("Не сохранять", ButtonBar.ButtonData.NO);
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION,
                primer ? "Сохранить изменённый пример в новый файл?"
                        : "Сохранить изменения в файле «" + otkrytyyFayl.put().getFileName() + "»?",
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
        TablicyRazbora vhod = analiz.leksika();
        vypolnitVFone("Проверка синтаксиса…", () -> lrRazbor.postroitDerevo(vhod.leksemy(), vhod.konecVvoda()),
                this::pokazatSintaksis, oshibka -> sostoyanie.setText("Ошибка проверки синтаксиса: " + oshibka.getMessage()));
    }

    @FXML
    private void proveritSemantiku() {
        Derevo.Programma programma = analiz.programma();
        vypolnitVFone("Проверка семантики…", () -> semanticheskiyAnaliz.proverit(programma),
                this::pokazatSemantiku, oshibka -> sostoyanie.setText("Ошибка проверки семантики: " + oshibka.getMessage()));
    }

    @FXML
    private void sgenerirovatBaytkod() {
        if (zanyato || !analiz.mozhnoGenerirovat()) {
            return;
        }
        DirectoryChooser vybor = vyborPapkiBaytkoda();
        File papka = vybor.showDialog(otkryt.getScene().getWindow());
        if (papka == null) {
            return;
        }
        sohranitBaytkod(papka.toPath());
    }

    private static DirectoryChooser vyborPapkiBaytkoda() {
        DirectoryChooser vybor = new DirectoryChooser();
        vybor.setTitle("Папка для файлов байткода");
        Path papkaProekta = Path.of("").toAbsolutePath();
        try {
            vybor.setInitialDirectory(Files.createDirectories(papkaProekta.resolve("baytkod")).toFile());
        } catch (IOException e) {
            // Если папка недоступна, оставляем системный выбор папки.
        }
        return vybor;
    }

    private void sohranitBaytkod(Path papka) {
        Derevo.Programma programma = analiz.programma();
        String imyaFayla = otkrytyyFayl.put().getFileName().toString();
        vypolnitVFone("Генерация байткода…", () -> EksportBaytkoda.sohranit(programma, papka, imyaFayla), rezultat -> {
            if (oknoListinga == null) {
                oknoListinga = new OknoListinga(otkryt.getScene().getWindow(), panelTablic);
            }
            oknoListinga.obnovit(otkrytyyFayl.put().getFileName().toString(), rezultat.tekstListinga(),
                    rezultat.klass().getParent());
            pokazatItogProverki();
            otkrytListing.setVisible(true);
            pokazatListing();
        }, oshibka -> sostoyanie.setText("Не удалось подготовить файлы байткода. " + oshibka.getMessage()));
    }

    @FXML
    private void pokazatListing() {
        oknoListinga.pokazat();
    }

    @FXML
    private void sohranitFayl() {
        sohranitFayl(null);
    }

    private void sohranitFayl(Runnable posleSohraneniya) {
        sohranitFayl(posleSohraneniya, false);
    }

    private void sohranitFayl(Runnable posleSohraneniya, boolean kopiya) {
        if (!estNesohranennyePravki()) {
            return;
        }
        IshodnyyFayl fayl = otkrytyyFayl;
        Path putKopii = null;
        if (kopiya || fayl.gotovyyPrimer()) {
            putKopii = vybratPutKopii(fayl.put());
            if (putKopii == null) {
                Platform.runLater(this::obnovitVyborTesta);
                return;
            }
        }

        Path novyyPut = putKopii;
        String kod = ishodnyyKod.getText();
        String diagnostika = tekstItogaProverki();
        vypolnitVFone("Сохранение файла…",
                () -> novyyPut == null ? fayl.sohranit(kod) : fayl.sohranitKopiyu(novyyPut, kod), sohranennyy -> {
            otkrytyyFayl = sohranennyy;
            sohranennyyKod = kod;
            obnovitImyaFayla();
            obnovitVyborTesta();
            sostoyanie.setText("Сохранено: " + sohranennyy.put().getFileName()
                    + (diagnostika.isEmpty() ? "" : " · " + diagnostika));
            pokazatZagolovokProverki();
        }, oshibka -> {
            sostoyanie.setText("Ошибка сохранения: " + oshibka.getMessage());
            obnovitVyborTesta();
            if (oshibka instanceof IshodnyyFayl.KonfliktVersiy) {
                predlozhitKopiyu(oshibka.getMessage(), posleSohraneniya);
            }
        }, posleSohraneniya);
    }

    private void predlozhitKopiyu(String prichina, Runnable posleSohraneniya) {
        ButtonType kopiya = new ButtonType("Сохранить копию…", ButtonBar.ButtonData.YES);
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION, prichina, kopiya, ButtonType.CANCEL);
        dialog.setTitle("Конфликт сохранения");
        dialog.setHeaderText("Сохранить правки в новый файл?");
        dialog.initOwner(otkryt.getScene().getWindow());
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == kopiya) {
            sohranitFayl(posleSohraneniya, true);
        }
    }

    private Path vybratPutKopii(Path primer) {
        FileChooser vybor = new FileChooser();
        vybor.setTitle("Сохранение копии исходного файла");
        vybor.getExtensionFilters().add(new FileChooser.ExtensionFilter("Исходный код Рапиры", "*.rap"));
        String imya = primer.getFileName().toString();
        int rasshirenie = imya.lastIndexOf('.');
        vybor.setInitialFileName(imya.substring(0, rasshirenie > 0 ? rasshirenie : imya.length()) + "-kopiya.rap");
        File domashnyayaPapka = new File(System.getProperty("user.home"));
        if (domashnyayaPapka.isDirectory()) {
            vybor.setInitialDirectory(domashnyayaPapka);
        }
        File vybrannyy = vybor.showSaveDialog(otkryt.getScene().getWindow());
        return vybrannyy == null ? null : vybrannyy.toPath();
    }

    private <T> void vypolnitVFone(String status, Callable<T> deystvie, Consumer<T> gotov,
                                  Consumer<Throwable> priOshibke) {
        vypolnitVFone(status, deystvie, gotov, priOshibke, null);
    }

    private <T> void vypolnitVFone(String status, Callable<T> deystvie, Consumer<T> gotov,
                                  Consumer<Throwable> priOshibke, Runnable posleUspeha) {
        ustanovitZanyatost(true);
        sostoyanie.setText(status);

        Task<T> zadacha = new Task<>() {
            @Override
            protected T call() throws Exception {
                return deystvie.call();
            }
        };
        // Обработчики завершения Task работают в потоке JavaFX и обновляют элементы окна.
        zadacha.setOnSucceeded(sobytie -> {
            try {
                gotov.accept(zadacha.getValue());
            } finally {
                ustanovitZanyatost(false);
            }
            if (posleUspeha != null) {
                posleUspeha.run();
            }
        });
        zadacha.setOnFailed(sobytie -> {
            ustanovitZanyatost(false);
            priOshibke.accept(zadacha.getException());
        });
        zapustitVFone(zadacha);
    }

    private void pokazatFayl(IshodnyyFayl.Prochitannyy prochitannyy) {
        ochistitTablicy();
        String kod = prochitannyy.kod().replace("\r\n", "\n").replace('\r', '\n');
        ishodnyyKod.setText(kod);
        sohranennyyKod = ishodnyyKod.getText();
        // Если JavaFX отфильтровал символы, проверяем оригинал и защищаем файл от перезаписи.
        zagruzhennyyKod = kod.equals(sohranennyyKod) ? null : kod;
        preduprezhdenieRedaktora.setVisible(zagruzhennyyKod != null);
        otkrytyyFayl = prochitannyy.fayl();
        obnovitImyaFayla();
        obnovitVyborTesta();
        ishodnyyKod.positionCaret(0);
        sostoyanie.setText("Начните с лексической проверки.");
        rabochayaOblast.setVisible(true);
    }

    private void pokazatLeksiku(TablicyRazbora rezultat) {
        analiz.zapisatLeksiku(rezultat);
        panelTablicController.pokazat(rezultat);
        if (!rezultaty.getItems().contains(panelTablic)) {
            rezultaty.getItems().add(panelTablic);
            rezultaty.setDividerPositions(dolyaRedaktora);
        }
        pokazatItogProverki();
    }

    private void pokazatSintaksis(LrRazbor.Rezultat rezultat) {
        analiz.zapisatSintaksis(rezultat);
        pokazatItogProverki();
    }

    private void pokazatSemantiku(SemanticheskiyAnaliz.Oshibka oshibka) {
        analiz.zapisatSemantiku(oshibka);
        pokazatItogProverki();
    }

    private static void zapustitVFone(Task<?> zadacha) {
        Thread potok = new Thread(zadacha, "rapira-fayl");
        potok.setDaemon(true);
        potok.start();
    }

    private void pokazatDiagnostiku(DiagnostikaRazbora diagnostika) {
        tipOshibki.setText(diagnostika.zagolovok());
        mestoOshibki.setText("Строка %d, столбец %d".formatted(diagnostika.stroka(), diagnostika.stolbec()));
        mestoOshibki.setAccessibleText("Перейти к ошибке. " + mestoOshibki.getText());
        opisanieOshibki.setText(diagnostika.soobshchenie());
        ozhidanie.setText(diagnostika.ozhidanie());
        panelDiagnostiki.setVisible(true);
    }

    @FXML
    private void pereytiKOshibke() {
        DiagnostikaRazbora diagnostika = analiz.diagnostika();
        var stroki = ishodnyyKod.getParagraphs();
        int indeksStroki = diagnostika.stroka() - 1;
        int poziciya = 0;
        for (int i = 0; i < indeksStroki; i++) {
            poziciya += stroki.get(i).length() + 1;
        }
        ishodnyyKod.positionCaret(poziciya + diagnostika.stolbec() - 1);
        ishodnyyKod.requestFocus();
    }

    private void pokazatItogProverki() {
        DiagnostikaRazbora diagnostika = analiz.diagnostika();
        if (diagnostika == null) {
            panelDiagnostiki.setVisible(false);
        } else {
            pokazatDiagnostiku(diagnostika);
        }
        sostoyanie.setText(tekstItogaProverki());
        pokazatZagolovokProverki();
    }

    private String tekstItogaProverki() {
        TablicyRazbora leksika = analiz.leksika();
        if (leksika == null) {
            return "Проверьте лексику.";
        }
        if (analiz.diagnostika() != null) {
            return "";
        }
        if (analiz.semantikaProverena()) {
            return "Лексем: " + leksika.leksemy().size()
                    + " · Идентификаторов: " + leksika.identifikatory().size()
                    + " · Констант: " + leksika.konstanty().size();
        }
        return analiz.sintaksisProveren() ? "Можно проверить семантику."
                : "Лексических ошибок нет. Можно проверить синтаксис.";
    }

    private void pokazatZagolovokProverki() {
        if (oknoListinga != null && oknoListinga.estListing()) {
            uspeshnayaProverka.setText("Байткод сгенерирован");
        } else {
            uspeshnayaProverka.setText(analiz.semantikaProverena()
                    ? "Семантических ошибок нет" : "Синтаксических ошибок нет");
        }
        uspeshnayaProverka.setVisible(analiz.sintaksisProveren() && analiz.diagnostika() == null);
    }

    private void ochistitTablicy() {
        analiz.sbrosit();
        panelDiagnostiki.setVisible(false);
        zakrytTrassu();
        otkrytListing.setVisible(false);
        if (oknoListinga != null) {
            oknoListinga.ochistit();
        }
        if (rezultaty.getItems().contains(panelTablic)) {
            dolyaRedaktora = rezultaty.getDividers().get(0).getPosition();
            rezultaty.getItems().remove(panelTablic);
        }
        panelTablicController.ochistit();
    }

    private void ustanovitZanyatost(boolean zanyato) {
        this.zanyato = zanyato;
        obnovitKnopkiAnaliza();
        obnovitKnopkuSohraneniya();
        ishodnyyKod.setEditable(!zanyato && zagruzhennyyKod == null);
        spisokTestov.setDisable(zanyato);
        otkryt.setDisable(zanyato);
    }

    private void obnovitVyborTesta() {
        var vybor = spisokTestov.getSelectionModel();
        var primery = spisokTestov.getItems();
        if (otkrytyyFayl != null) {
            for (int i = 0; i < primery.size(); i++) {
                if (primery.get(i).put().equals(otkrytyyFayl.put())) {
                    if (vybor.getSelectedIndex() != i) {
                        vybor.select(i);
                        spisokTestov.scrollTo(i);
                    }
                    return;
                }
            }
        }
        vybor.clearSelection();
    }

    private void obnovitImyaFayla() {
        String imya = otkrytyyFayl.put().getFileName().toString();
        fayl.setText(otkrytyyFayl.gotovyyPrimer() ? "Готовый пример · " + imya : imya);
    }

    private void obnovitKnopkuSohraneniya() {
        sohranitFayl.setText(otkrytyyFayl != null && otkrytyyFayl.gotovyyPrimer()
                ? "Сохранить копию…" : "Сохранить файл");
        sohranitFayl.setDisable(zanyato || !estNesohranennyePravki());
    }

    private boolean estNesohranennyePravki() {
        return otkrytyyFayl != null && zagruzhennyyKod == null && !ishodnyyKod.getText().equals(sohranennyyKod);
    }

    @FXML
    private void pokazatHodRazbora() {
        if (oknoTrassy != null) {
            oknoTrassy.toFront();
            return;
        }

        TablicyRazbora vhod = analiz.leksika();
        vypolnitVFone("Построение хода LR-разбора…", () -> {
            LrTrassa trassa = new LrTrassa();
            lrRazbor.razobrat(vhod.leksemy(), vhod.konecVvoda(), trassa);
            return trassa;
        }, trassa -> {
            pokazatItogProverki();
            try {
                oknoTrassy = OknoTrassy.sozdat(otkryt.getScene().getWindow(), trassa);
                oknoTrassy.setOnHidden(skrytie -> oknoTrassy = null);
                oknoTrassy.show();
            } catch (IOException e) {
                sostoyanie.setText("Ошибка открытия хода LR-разбора: " + e.getMessage());
            }
        }, oshibka -> sostoyanie.setText("Ошибка построения хода LR-разбора: " + oshibka.getMessage()));
    }

    private void obnovitKnopkiAnaliza() {
        boolean leksikaProydena = analiz.leksikaProydena();
        boolean estProgramma = analiz.programma() != null;
        proveritLeksiku.setDisable(zanyato || otkrytyyFayl == null || leksikaProydena);
        proveritSintaksis.setDisable(zanyato || !leksikaProydena || analiz.sintaksisProveren());
        proveritSemantiku.setDisable(zanyato || !estProgramma || analiz.semantikaProverena());
        sgenerirovatBaytkod.setDisable(zanyato || !analiz.mozhnoGenerirovat());
        proveritLeksiku.pseudoClassStateChanged(ETAP_PROYDEN, leksikaProydena);
        proveritSintaksis.pseudoClassStateChanged(ETAP_PROYDEN, estProgramma);
        proveritSemantiku.pseudoClassStateChanged(ETAP_PROYDEN, analiz.mozhnoGenerirovat());
        hodRazbora.setVisible(analiz.sintaksisProveren());
        hodRazbora.setDisable(zanyato);
    }

    private void zakrytTrassu() {
        if (oknoTrassy != null) {
            oknoTrassy.hide();
        }
    }

}
