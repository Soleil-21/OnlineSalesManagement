package controller;

import model.*;
import java.math.BigDecimal;
import java.util.List;

/** Application API used by the presentation tier. */
public interface ISalesService {
    void registerCustomer(String username, String fullName, String email, String address, char[] password);
    Person login(String username, char[] password);
    void logout();
    List<Product> getAllProducts();
    List<Product> searchProducts(String keyword);
    void addProduct(String name, String category, BigDecimal price, int stock);
    void editProduct(int id, String name, String category, BigDecimal price);
    void changeStock(int id, int amount);
    void setProductActive(int id, boolean active);
    void addToCart(int productId, int quantity);
    void changeCartQuantity(int productId, int quantity);
    void removeFromCart(int productId);
    List<OrderItem> getCartItems();
    BigDecimal getCartSubtotal();
    int getCartDiscount();
    BigDecimal getCartTotal();
    int placeOrder();
    List<Order.Summary> getOrderHistory();
    List<Order.Line> getOrderDetails(int orderId);
    void cancelOrder(int orderId);
    void completeOrder(int orderId);
}
