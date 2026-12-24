module kg.ecla.themis {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;                                  // JDBC API
    requires org.xerial.sqlitejdbc;                     // SQLite driver

    opens kg.ecla.themis.model to javafx.base;          // TableView columns
    opens kg.ecla.themis.controller to javafx.fxml;     // @FXML fields and handlers
    opens kg.ecla.themis.columns to javafx.fxml;        // column drawings used in FXML

    exports kg.ecla.themis;
}
