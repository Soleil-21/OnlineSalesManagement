package model;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class Order {
    private int orderId;
    private int customerId;
    private Timestamp orderDate;
    private double totalAmount;
    private String status;
    private List<OrderItem> items = new ArrayList<>();

    public Order() {}

    public Order(int orderId, int customerId, Timestamp orderDate, double totalAmount, String status) {
        this.orderId = orderId;
        this.customerId = customerId;
        this.orderDate = orderDate;
        this.totalAmount = totalAmount;
        this.status = status;
    }

    public void addItem(OrderItem item) {
        items.add(item);
    }

    // Overloading Method 1: Tính tổng tiền gốc
    public double calculateTotal() {
        double sum = 0;
        for (OrderItem item : items) {
            sum += item.getSubTotal();
        }
        this.totalAmount = sum;
        return sum;
    }

    // Overloading Method 2: Tính tổng tiền có áp dụng % giảm giá (Discount)
    public double calculateTotal(double discountPercent) {
        double rawTotal = calculateTotal();
        this.totalAmount = rawTotal * (1.0 - (discountPercent / 100.0));
        return this.totalAmount;
    }

    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }
    public int getCustomerId() { return customerId; }
    public void setCustomerId(int customerId) { this.customerId = customerId; }
    public Timestamp getOrderDate() { return orderDate; }
    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public List<OrderItem> getItems() { return items; }
}