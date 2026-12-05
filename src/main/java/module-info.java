module rapira.lexika {
    requires javafx.controls;
    requires javafx.fxml;

    exports rapira.interfeys to javafx.graphics;
    opens rapira.interfeys to javafx.fxml;
}
