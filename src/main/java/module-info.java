module rapira.lexika {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.desktop;
    requires jdk.jdeps;
    requires org.objectweb.asm;

    exports rapira.interfeys to javafx.graphics;
    opens rapira.interfeys to javafx.fxml;
}
