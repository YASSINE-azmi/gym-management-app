module com.gym {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires org.xerial.sqlitejdbc;
    requires com.google.zxing;

    exports com.gym;
    opens com.gym.controller to javafx.fxml;
}
