package com.atlashish.prenotazioni.product;

import com.atlashish.prenotazioni.product.ProductController.ProductRequest;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Something the salon sells at the desk. Customers can look, not buy online. */
@Entity
public class Product {

    public enum Category { CAPELLI, BARBA, STYLING }

    /** Picks the drawing shown for the product. */
    public enum Packaging { BOTTLE, JAR, TUBE, SPRAY }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String description;
    @Enumerated(EnumType.STRING)
    private Category category;
    @Enumerated(EnumType.STRING)
    private Packaging packaging;
    private String sizeLabel;
    private int priceCents;
    private boolean inStock;
    private boolean active;

    protected Product() {
    }

    public Product(ProductRequest request) {
        update(request);
    }

    void update(ProductRequest r) {
        this.name = r.name();
        this.description = r.description() == null ? "" : r.description();
        this.category = r.category();
        this.packaging = r.packaging();
        this.sizeLabel = r.sizeLabel() == null ? "" : r.sizeLabel();
        this.priceCents = r.priceCents();
        this.inStock = r.inStock();
        this.active = r.active();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public Category getCategory() { return category; }
    public Packaging getPackaging() { return packaging; }
    public String getSizeLabel() { return sizeLabel; }
    public int getPriceCents() { return priceCents; }
    public boolean isInStock() { return inStock; }
    public boolean isActive() { return active; }
}
