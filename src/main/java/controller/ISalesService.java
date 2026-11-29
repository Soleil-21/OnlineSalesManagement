package controller;

import model.Order;
import model.Person;
import model.Product;
import java.util.List;

public interface ISalesService {
    Person login(String username, String password);
    List<Product> getAllProducts();
    List<Product> searchProducts(String keyword);
    boolean addProduct(String name, String category, double price, int stock);
    boolean placeOrder(Order order);
    List<String[]> getAllOrders();
}