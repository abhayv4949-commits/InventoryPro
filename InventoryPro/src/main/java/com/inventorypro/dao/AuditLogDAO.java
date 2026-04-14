package com.inventorypro.dao;

import com.inventorypro.DBConnection;
import com.inventorypro.model.AuditLogEntry;
import javafx.collections.*;
import java.sql.*;

public class AuditLogDAO {

    public ObservableList<AuditLogEntry> getAll() {
        ObservableList<AuditLogEntry> list = FXCollections.observableArrayList();
        String sql = "SELECT * FROM audit_logs ORDER BY id DESC LIMIT 200";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next())
                list.add(new AuditLogEntry(
                    rs.getInt("id"), rs.getString("username"),
                    rs.getString("action"), rs.getString("description"),
                    rs.getString("created_at") != null ?
                        rs.getString("created_at") : ""
                ));
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }
}