package rapira.interfeys;

import java.io.IOException;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public final class OknoLeksem extends Application {
    @Override
    public void start(Stage okno) throws IOException {
        FXMLLoader zagruzchik = new FXMLLoader(OknoLeksem.class.getResource("okno-leksem.fxml"));
        okno.setScene(new Scene(zagruzchik.load()));
        UpravlenieOknom upravlenie = zagruzchik.getController();
        okno.setOnCloseRequest(sobytie -> {
            sobytie.consume();
            upravlenie.zakrytOkno();
        });
        okno.setTitle("Рапира — анализ исходного кода");
        okno.setMinWidth(900);
        okno.setMinHeight(480);
        okno.show();
    }
}
