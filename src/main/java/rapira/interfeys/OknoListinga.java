package rapira.interfeys;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Path;

import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;

final class OknoListinga {
    private static final double SHIRINA_OKNA = 680;
    private static final double OTSTUP = 8;

    private final Window vladelec;
    private final TabPane vkladki;
    private final Stage okno = new Stage();
    private final StackPane obolochka = new StackPane();
    private final Tab vkladka = new Tab("Байткод JVM");
    private final TextArea listing = new TextArea();
    private final TextField putPapki = new TextField();
    private final VBox panel;
    private Path papka;

    OknoListinga(Window vladelec, TabPane vkladki) {
        this.vladelec = vladelec;
        this.vkladki = vkladki;
        listing.setEditable(false);
        listing.setWrapText(false);
        listing.setAccessibleText("Листинг байткода JVM");
        listing.getStyleClass().add("source-code");
        VBox.setVgrow(listing, Priority.ALWAYS);

        putPapki.setEditable(false);
        putPapki.setAccessibleText("Папка с файлами байткода");
        putPapki.setMinWidth(0);
        HBox.setHgrow(putPapki, Priority.ALWAYS);
        Button otkrytPapku = new Button("Открыть папку");
        otkrytPapku.setMinWidth(Button.USE_PREF_SIZE);
        otkrytPapku.getStyleClass().add("secondary-action");
        otkrytPapku.setOnAction(sobytie -> otkrytPapku());
        otkrytPapku.setDisable(!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN));

        panel = new VBox(8, new HBox(8, putPapki, otkrytPapku), listing);
        panel.getStyleClass().add("code-panel");

        Scene scena = new Scene(obolochka, SHIRINA_OKNA, 500);
        scena.getStylesheets().add(OknoListinga.class.getResource("rapira.css").toExternalForm());
        okno.initOwner(vladelec);
        okno.setMinWidth(400);
        okno.setMinHeight(240);
        okno.setScene(scena);
    }

    void obnovit(String imyaIshodnika, String tekst, Path papka) {
        this.papka = papka;
        okno.setTitle("Байткод JVM · " + imyaIshodnika);
        putPapki.setText(papka.toString());
        putPapki.setTooltip(new Tooltip(papka.toString()));
        putPapki.positionCaret(0);
        listing.setText(tekst);
        listing.positionCaret(0);
        listing.setScrollTop(0);
        listing.setScrollLeft(0);
    }

    boolean estListing() {
        return papka != null;
    }

    void pokazat() {
        if (okno.isShowing()) {
            okno.toFront();
            return;
        }
        var ekrany = Screen.getScreensForRectangle(vladelec.getX(), vladelec.getY(),
                vladelec.getWidth(), vladelec.getHeight());
        Rectangle2D granicy = (ekrany.isEmpty() ? Screen.getPrimary() : ekrany.get(0)).getVisualBounds();
        double shirina = Double.isNaN(okno.getWidth()) ? SHIRINA_OKNA + 16 : okno.getWidth();
        double sprava = vladelec.getX() + vladelec.getWidth() + OTSTUP;
        double sleva = vladelec.getX() - OTSTUP - shirina;
        if (sprava + shirina <= granicy.getMaxX() || sleva >= granicy.getMinX()) {
            ubratVkladku();
            obolochka.getChildren().setAll(panel);
            okno.setX(sprava + shirina <= granicy.getMaxX() ? sprava : sleva);
            double vysota = Double.isNaN(okno.getHeight()) ? 540 : okno.getHeight();
            okno.setY(Math.max(granicy.getMinY(), Math.min(vladelec.getY(), granicy.getMaxY() - vysota)));
            okno.show();
            okno.toFront();
        } else {
            obolochka.getChildren().clear();
            if (!vkladki.getTabs().contains(vkladka)) {
                vkladka.setContent(panel);
                vkladki.getTabs().add(vkladka);
            }
            vkladki.getSelectionModel().select(vkladka);
        }
    }

    void ochistit() {
        okno.hide();
        ubratVkladku();
        listing.clear();
        putPapki.clear();
        putPapki.setTooltip(null);
        papka = null;
    }

    private void ubratVkladku() {
        vkladka.setContent(null);
        vkladki.getTabs().remove(vkladka);
    }

    private void otkrytPapku() {
        try {
            Desktop.getDesktop().open(papka.toFile());
        } catch (IOException | IllegalArgumentException e) {
            Alert dialog = new Alert(Alert.AlertType.ERROR, "Не удалось открыть папку. " + e.getMessage());
            dialog.setTitle("Папка с байткодом");
            dialog.setHeaderText(null);
            dialog.initOwner(panel.getScene().getWindow());
            dialog.show();
        }
    }
}
