package dao;

import model.*;
import java.sql.SQLException;
import java.util.List;

/** Data access API; implementation can be replaced in controller tests. */
public interface ISalesDAO {
    boolean registerCustomer(String username, String fullName, String email, String address, char[] password) throws SQLException;
    Person authenticateUser(String username, char[] password) throws SQLException;
    List<Product> searchProducts(String keyword, boolean includeInactive) throws SQLException;
    Product findProduct(int productId) throws SQLException;
    void insertProduct(Product product) throws SQLException;
    void updateProduct(Product product) throws SQLException;
    void changeStock(int productId, int amount) throws SQLException;
    void setActive(int productId, boolean active) throws SQLException;
    int createOrder(int customerId, List<OrderItem> items) throws SQLException;
    List<Order.Summary> getOrderHistory(Integer customerId) throws SQLException;
    List<Order.Line> getOrderDetails(int orderId, Integer customerId) throws SQLException;
    void cancelOrder(int orderId, Integer customerId) throws SQLException;
    void completeOrder(int orderId) throws SQLException;
}
