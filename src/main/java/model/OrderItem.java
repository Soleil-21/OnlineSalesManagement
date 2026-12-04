package model;

import java.math.BigDecimal;
import java.util.Objects;

/** Immutable snapshot of a product at the time it is added to the cart. */
public final class OrderItem {
    private final Product product;
    private final int quantity;
    private final BigDecimal unitPrice;
    public OrderItem(Product product, int quantity) {
        this.product = Objects.requireNonNull(product).copy();
        if (product.getProductId() <= 0 || quantity <= 0) throw new IllegalArgumentException("Invalid item or quantity");
        this.quantity = quantity; this.unitPrice = product.getPrice();
    }
    // Package-private: Order uses the ID without exposing a mutable product.
    int productId() { return product.getProductId(); }
    public Product getProduct() { return product.copy(); }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getSubTotal() { return unitPrice.multiply(BigDecimal.valueOf(quantity)); }
}
