package com.inventorypro.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    private String username;
    private String action;
    private String description;
    @Column(name = "timestamp")
    private LocalDateTime timestamp;
    @PrePersist
    protected void onCreate() {
        if (timestamp == null) timestamp = LocalDateTime.now();
    }
    // ── Constructors ──────────────────────────────────────
    public AuditLog() {}

    public AuditLog(String username, String action, String description) {
        this.username    = username;
        this.action      = action;
        this.description = description;
        this.timestamp   = LocalDateTime.now();
    }
    public int           getId()                   { return id; }
    public void          setId(int id)             { this.id = id; }
    public String        getUsername()             { return username; }
    public void          setUsername(String u)     { this.username = u; }
    public String        getAction()               { return action; }
    public void          setAction(String a)       { this.action = a; }
    public String        getDescription()          { return description; }
    public void          setDescription(String d)  { this.description = d; }
    public LocalDateTime getTimestamp()            { return timestamp; }
    public void          setTimestamp(LocalDateTime t) { this.timestamp = t; }
}
