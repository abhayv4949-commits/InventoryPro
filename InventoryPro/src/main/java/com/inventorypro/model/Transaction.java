package com.inventorypro.model;

import javafx.beans.property.*;

public class Transaction {
    private final IntegerProperty id       = new SimpleIntegerProperty();
    private final IntegerProperty productId= new SimpleIntegerProperty();
    private final StringProperty  productName = new SimpleStringProperty();
    private final StringProperty  type     = new SimpleStringProperty();
    private final IntegerProperty quantity = new SimpleIntegerProperty();
    private final StringProperty  date     = new SimpleStringProperty();
    private final StringProperty  note     = new SimpleStringProperty();

    public Transaction(int id, int productId, String productName,
                       String type, int quantity, String date, String note) {
        this.id.set(id); this.productId.set(productId);
        this.productName.set(productName); this.type.set(type);
        this.quantity.set(quantity); this.date.set(date); this.note.set(note);
    }

    public int getId()            { return id.get(); }
    public int getProductId()     { return productId.get(); }
    public String getProductName(){ return productName.get(); }
    public String getType()       { return type.get(); }
    public int getQuantity()      { return quantity.get(); }
    public String getDate()       { return date.get(); }
    public String getNote()       { return note.get(); }

    public IntegerProperty idProperty()          { return id; }
    public StringProperty  productNameProperty() { return productName; }
    public StringProperty  typeProperty()        { return type; }
    public IntegerProperty quantityProperty()    { return quantity; }
    public StringProperty  dateProperty()        { return date; }
    public StringProperty  noteProperty()        { return note; }
}