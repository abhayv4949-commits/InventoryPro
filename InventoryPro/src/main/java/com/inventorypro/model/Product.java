package com.inventorypro.model;

import javafx.beans.property.*;

public class Product {
    private final IntegerProperty    id            = new SimpleIntegerProperty();
    private final StringProperty     name          = new SimpleStringProperty();
    private final StringProperty     category      = new SimpleStringProperty();
    private final IntegerProperty    quantity      = new SimpleIntegerProperty();
    private final DoubleProperty     price         = new SimpleDoubleProperty();
    private final IntegerProperty    reorderLevel  = new SimpleIntegerProperty();
    private final IntegerProperty    leadTimeDays  = new SimpleIntegerProperty();
    private final DoubleProperty     avgWeeklySales= new SimpleDoubleProperty();

    public Product() {}

    public Product(int id, String name, String category,
                   int quantity, double price, int reorderLevel,
                   int leadTimeDays, double avgWeeklySales) {
        setId(id); setName(name); setCategory(category);
        setQuantity(quantity); setPrice(price);
        setReorderLevel(reorderLevel);
        setLeadTimeDays(leadTimeDays);
        setAvgWeeklySales(avgWeeklySales);
    }

    // ID
    public int getId()              { return id.get(); }
    public void setId(int v)        { id.set(v); }
    public IntegerProperty idProperty() { return id; }

    // Name
    public String getName()         { return name.get(); }
    public void setName(String v)   { name.set(v); }
    public StringProperty nameProperty() { return name; }

    // Category
    public String getCategory()       { return category.get(); }
    public void setCategory(String v) { category.set(v); }
    public StringProperty categoryProperty() { return category; }

    // Quantity
    public int getQuantity()          { return quantity.get(); }
    public void setQuantity(int v)    { quantity.set(v); }
    public IntegerProperty quantityProperty() { return quantity; }

    // Price
    public double getPrice()          { return price.get(); }
    public void setPrice(double v)    { price.set(v); }
    public DoubleProperty priceProperty() { return price; }

    // Reorder Level
    public int getReorderLevel()       { return reorderLevel.get(); }
    public void setReorderLevel(int v) { reorderLevel.set(v); }
    public IntegerProperty reorderLevelProperty() { return reorderLevel; }

    // Lead Time
    public int getLeadTimeDays()        { return leadTimeDays.get(); }
    public void setLeadTimeDays(int v)  { leadTimeDays.set(v); }
    public IntegerProperty leadTimeDaysProperty() { return leadTimeDays; }

    // Avg Weekly Sales
    public double getAvgWeeklySales()        { return avgWeeklySales.get(); }
    public void setAvgWeeklySales(double v)  { avgWeeklySales.set(v); }
    public DoubleProperty avgWeeklySalesProperty() { return avgWeeklySales; }

    // Low stock check
    public boolean isLowStock() {
        return getQuantity() <= getReorderLevel();
    }

    @Override
    public String toString() { return getName(); }
}