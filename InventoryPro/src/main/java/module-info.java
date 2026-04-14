module com.inventorypro {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires java.net.http; 
    requires mysql.connector.j;
    requires org.json;
    requires org.apache.commons.csv;

    opens com.inventorypro            to javafx.fxml;
    opens com.inventorypro.ui         to javafx.fxml;
    opens com.inventorypro.model      to javafx.base;

    exports com.inventorypro;
    exports com.inventorypro.ui;
    exports com.inventorypro.model;
    exports com.inventorypro.dao;
    exports com.inventorypro.ai;
    exports com.inventorypro.util;
}