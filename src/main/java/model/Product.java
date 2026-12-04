package model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Product {
    private final int productId;
    private final String productName, category;
    private final BigDecimal price;
    private int stockQuantity;
    private final boolean active;
    public Product(int id, String name, String category, BigDecimal price, int stock) {
        this(id, name, category, price, stock, true);
    }
    public Product(int id, String name, String category, BigDecimal price, int stock, boolean active) {
        if (id < 0 || stock < 0) throw new IllegalArgumentException("Invalid ID or stock");
        this.productId = id; this.productName = text(name, 150); this.category = text(category, 50);
        if (price == null || price.signum() <= 0 || price.compareTo(new BigDecimal("99999999.99")) > 0)
            throw new IllegalArgumentException("Price must be positive and within range");
        try { this.price = price.setScale(2, RoundingMode.UNNECESSARY); }
        catch (ArithmeticException e) { throw new IllegalArgumentException("Price must have at most two decimal places"); }
        this.stockQuantity = stock; this.active = active;
    }
    private static String text(String s, int max) {
        if (s == null || s.isBlank() || s.strip().length() > max) throw new IllegalArgumentException("Invalid product name or category");
        return s.strip();
    }
    public int getProductId() { return productId; }
    public String getProductName() { return productName; }
    public String getCategory() { return category; }
    public BigDecimal getPrice() { return price; }
    public int getStockQuantity() { return stockQuantity; }
    public boolean isActive() { return active; }
    // Overloading: in-memory only. Persistent stock changes are performed by the DAO.
    public boolean updateStock() { return updateStock(-1); }
    public boolean updateStock(int change) {
        long next = (long) stockQuantity + change;
        if (next < 0 || next > Integer.MAX_VALUE) return false;
        stockQuantity = (int) next; return true;
    }
    public Product copy() { return new Product(productId, productName, category, price, stockQuantity, active); }
    @Override public String toString() { return productName + " ($" + price + ")"; }
}
