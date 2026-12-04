package model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class Order {
    public enum Status { PENDING, COMPLETED, CANCELLED }
    public record Summary(int orderId, int customerId, String customerName, java.time.LocalDateTime orderDate,
                          BigDecimal subtotal, int discountPercent, BigDecimal totalAmount, Status status) {}
    public record Line(int productId, String productName, int quantity, BigDecimal unitPrice) {
        public BigDecimal subtotal() { return unitPrice.multiply(BigDecimal.valueOf(quantity)); }
    }
    private final int customerId;
    private final List<OrderItem> items = new ArrayList<>();
    public Order(int customerId) {
        if (customerId <= 0) throw new IllegalArgumentException("Invalid customer");
        this.customerId = customerId;
    }
    public int getCustomerId() { return customerId; }
    public List<OrderItem> getItems() { return List.copyOf(items); }
    public void addItem(OrderItem item) {
        Objects.requireNonNull(item);
        int id = item.productId();
        for (OrderItem existing : items) if (existing.productId() == id)
            throw new IllegalArgumentException("Use changeQuantity for existing items");
        items.add(item);
    }
    public void removeItem(int productId) { items.removeIf(i -> i.productId() == productId); }
    public void changeQuantity(Product product, int quantity) {
        OrderItem replacement = new OrderItem(product, quantity);
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).productId() == product.getProductId()) { items.set(i, replacement); return; }
        }
        addItem(replacement);
    }
    public BigDecimal calculateTotal() {
        return items.stream().map(OrderItem::getSubTotal).reduce(new BigDecimal("0.00"), BigDecimal::add);
    }
    public BigDecimal calculateTotal(int discountPercent) {
        if (discountPercent < 0 || discountPercent > 100) throw new IllegalArgumentException("Discount must be between 0 and 100");
        return calculateTotal().multiply(BigDecimal.valueOf(100L - discountPercent)).movePointLeft(2).setScale(2, RoundingMode.HALF_UP);
    }
    // Example store policy, not chosen by customers.
    public int automaticDiscount() {
        BigDecimal total = calculateTotal();
        if (total.compareTo(new BigDecimal("200.00")) >= 0) return 10;
        if (total.compareTo(new BigDecimal("100.00")) >= 0) return 5;
        return 0;
    }
}
