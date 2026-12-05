package rapira.lexika;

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
        okno.setTitle("Лексический анализатор Рапиры");
        okno.setMinWidth(600);
        okno.setMinHeight(360);
        okno.show();
    }
}
