module rapira.lexika {
    requires javafx.controls;
    requires javafx.fxml;
    requires jdk.jdeps;
    requires org.objectweb.asm;

    exports rapira.interfeys to javafx.graphics;
    opens rapira.interfeys to javafx.fxml;
}
