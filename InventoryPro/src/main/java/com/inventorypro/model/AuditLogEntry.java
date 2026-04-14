package com.inventorypro.model;

import javafx.beans.property.*;

public class AuditLogEntry {
    private final IntegerProperty id       = new SimpleIntegerProperty();
    private final StringProperty  username = new SimpleStringProperty();
    private final StringProperty  action   = new SimpleStringProperty();
    private final StringProperty  description = new SimpleStringProperty();
    private final StringProperty  timestamp= new SimpleStringProperty();

    public AuditLogEntry(int id, String username, String action,
                         String description, String timestamp) {
        this.id.set(id); this.username.set(username);
        this.action.set(action); this.description.set(description);
        this.timestamp.set(timestamp);
    }

    public int    getId()          { return id.get(); }
    public String getUsername()    { return username.get(); }
    public String getAction()      { return action.get(); }
    public String getDescription() { return description.get(); }
    public String getTimestamp()   { return timestamp.get(); }

    public IntegerProperty idProperty()          { return id; }
    public StringProperty  usernameProperty()    { return username; }
    public StringProperty  actionProperty()      { return action; }
    public StringProperty  descriptionProperty() { return description; }
    public StringProperty  timestampProperty()   { return timestamp; }
}