package controller;

import dao.DatabaseManager;
import model.Order;
import model.Person;
import model.Product;
import java.util.List;

public class SalesController implements ISalesService {
    private final DatabaseManager dbManager;

    public SalesController() {
        this.dbManager = new DatabaseManager();
    }

    @Override
    public Person login(String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            return null;
        }
        return dbManager.authenticateUser(username.trim(), password.trim());
    }

    @Override
    public List<Product> getAllProducts() {
        return dbManager.getAllProducts();
    }

    @Override
    public List<Product> searchProducts(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return dbManager.getAllProducts();
        }
        return dbManager.searchProducts(keyword.trim());
    }

    @Override
    public boolean addProduct(String name, String category, double price, int stock) {
        if (name == null || name.isEmpty() || price <= 0 || stock < 0) {
            return false;
        }
        Product newProduct = new Product(0, name, category, price, stock);
        return dbManager.insertProduct(newProduct);
    }

    @Override
    public boolean placeOrder(Order order) {
        if (order == null || order.getItems().isEmpty()) {
            return false;
        }
        return dbManager.createOrder(order);
    }

    @Override
    public List<String[]> getAllOrders() {
        return dbManager.getOrderHistory();
    }
}