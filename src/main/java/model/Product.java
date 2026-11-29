package model;

public class Product {
    private int productId;
    public String productName;
    private String category;
    private double price;
    private int stockQuantity;

    public Product() {}

    public Product(int productId, String productName, String category, double price, int stockQuantity) {
        this.productId = productId;
        this.productName = productName;
        this.category = category;
        this.price = price;
        this.stockQuantity = stockQuantity;
    }

    // Overloading Method 1: Giảm tồn kho mặc định 1 đơn vị
    public boolean updateStock() {
        if (this.stockQuantity >= 1) {
            this.stockQuantity -= 1;
            return true;
        }
        return false;
    }

    // Overloading Method 2: Thay đổi tồn kho theo số lượng bất kỳ
    public boolean updateStock(int quantityChange) {
        if (this.stockQuantity + quantityChange >= 0) {
            this.stockQuantity += quantityChange;
            return true;
        }
        return false;
    }

    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public int getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(int stockQuantity) { this.stockQuantity = stockQuantity; }

    @Override
    public String toString() {
        return productId + " - " + productName + " ($" + price + ")";
    }
}