package com.inventorypro.model;

import jakarta.persistence.*;
@Entity
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    @Column(nullable = false)
    private String name;
    private String category;
    @Column(nullable = false)
    private int quantity;
    @Column(nullable = false)
    private double price;
    @Column(name = "reorder_level")
    private int reorderLevel;
    public Product() {}
    public Product(int id, String name, String category,
                   int quantity, double price, int reorderLevel) {
        this.id = id; this.name = name; this.category = category;
        this.quantity = quantity; this.price = price;
        this.reorderLevel = reorderLevel;
    }
    public int    getId()                 { return id; }
    public void   setId(int id)           { this.id = id; }
    public String getName()               { return name; }
    public void   setName(String n)       { this.name = n; }
    public String getCategory()           { return category; }
    public void   setCategory(String c)   { this.category = c; }
    public int    getQuantity()           { return quantity; }
    public void   setQuantity(int q)      { this.quantity = q; }
    public double getPrice()              { return price; }
    public void   setPrice(double p)      { this.price = p; }
    public int    getReorderLevel()       { return reorderLevel; }
    public void   setReorderLevel(int r)  { this.reorderLevel = r; }
    public boolean isLowStock() { return quantity <= reorderLevel; }
}
