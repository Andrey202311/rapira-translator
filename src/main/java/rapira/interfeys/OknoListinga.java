package rapira.interfeys;

import javafx.scene.Scene;
import javafx.scene.control.TextArea;
import javafx.scene.layout.StackPane;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;

final class OknoListinga {
    private final Stage okno = new Stage();
    private final TextArea listing = new TextArea();

    OknoListinga(Window vladelec) {
        listing.setEditable(false);
        listing.setWrapText(false);
        listing.setAccessibleText("Листинг байткода JVM");
        listing.getStyleClass().add("source-code");

        StackPane panel = new StackPane(listing);
        panel.getStyleClass().add("code-panel");
        Scene scena = new Scene(panel, 680, 500);
        scena.getStylesheets().add(OknoListinga.class.getResource("rapira.css").toExternalForm());

        okno.initOwner(vladelec);
        okno.setMinWidth(400);
        okno.setMinHeight(240);
        okno.setScene(scena);
        okno.setOnShown(sobytie -> {
            raspolozhitSprava(vladelec);
            okno.setOnShown(null);
        });
    }

    void obnovit(String imyaIshodnika, String tekst) {
        okno.setTitle("Байткод JVM · " + imyaIshodnika);
        listing.setText(tekst);
        listing.positionCaret(0);
        listing.setScrollTop(0);
        listing.setScrollLeft(0);
    }

    void pokazat() {
        okno.show();
        okno.toFront();
    }

    void ochistit() {
        okno.hide();
        listing.clear();
    }

    private void raspolozhitSprava(Window vladelec) {
        var ekrany = Screen.getScreensForRectangle(vladelec.getX(), vladelec.getY(),
                vladelec.getWidth(), vladelec.getHeight());
        var granicy = (ekrany.isEmpty() ? Screen.getPrimary() : ekrany.get(0)).getVisualBounds();
        double poziciyaX = Math.min(vladelec.getX() + vladelec.getWidth() + 8,
                granicy.getMaxX() - okno.getWidth());
        double verh = Math.min(vladelec.getY() + 48, granicy.getMaxY() - okno.getHeight());
        okno.setX(Math.max(granicy.getMinX(), poziciyaX));
        okno.setY(Math.max(granicy.getMinY(), verh));
    }
}
