module rapira.lexika {
    requires javafx.controls;
    requires javafx.fxml;

    exports rapira.lexika to javafx.graphics;
    opens rapira.lexika to javafx.fxml;
}
