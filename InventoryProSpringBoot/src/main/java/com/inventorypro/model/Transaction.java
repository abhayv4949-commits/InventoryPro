package com.inventorypro.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity
@Table(name = "transactions")
public class Transaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    @Column(name = "product_id")
    private int productId;
    private String type;        // IN or OUT
    private int quantity;
    @Column(name = "performed_by")
    private String performedBy;
    private String note;
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
    // ── Constructors ──────────────────────────────────────
    public Transaction() {}
    public Transaction(int productId, String type, int quantity,
                       String performedBy, String note) {
        this.productId   = productId;
        this.type        = type;
        this.quantity    = quantity;
        this.performedBy = performedBy;
        this.note        = note;
        this.createdAt   = LocalDateTime.now();
    }
    public int           getId()                    { return id; }
    public void          setId(int id)              { this.id = id; }
    public int           getProductId()             { return productId; }
    public void          setProductId(int p)        { this.productId = p; }
    public String        getType()                  { return type; }
    public void          setType(String t)          { this.type = t; }
    public int           getQuantity()              { return quantity; }
    public void          setQuantity(int q)         { this.quantity = q; }
    public String        getPerformedBy()           { return performedBy; }
    public void          setPerformedBy(String u)   { this.performedBy = u; }
    public String        getNote()                  { return note; }
    public void          setNote(String n)          { this.note = n; }
    public LocalDateTime getCreatedAt()             { return createdAt; }
    public void          setCreatedAt(LocalDateTime d) { this.createdAt = d; }
}
