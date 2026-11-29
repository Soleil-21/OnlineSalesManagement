package model;

public class OrderItem {
    private int itemId;
    private int orderId;
    private Product product;
    private int quantity;
    private double unitPrice;

    public OrderItem(int itemId, int orderId, Product product, int quantity, double unitPrice) {
        this.itemId = itemId;
        this.orderId = orderId;
        this.product = product;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public double getSubTotal() {
        return quantity * unitPrice;
    }

    public int getItemId() { return itemId; }
    public int getOrderId() { return orderId; }
    public Product getProduct() { return product; }
    public int getQuantity() { return quantity; }
    public double getUnitPrice() { return unitPrice; }
}