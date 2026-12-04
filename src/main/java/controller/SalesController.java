package controller;

import dao.ISalesDAO;
import model.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/** All session, role and cart rules live here, not in the Swing handlers. */
public final class SalesController implements ISalesService {
    private final ISalesDAO dao;
    private final Clock clock;
    private Person currentUser;
    private Order cart;
    private int failures;
    private long lockedUntil;
    public SalesController(ISalesDAO dao) { this(dao, Clock.systemUTC()); }
    public SalesController(ISalesDAO dao, Clock clock) { this.dao = Objects.requireNonNull(dao); this.clock = Objects.requireNonNull(clock); }
    @FunctionalInterface private interface DbCall<T> { T run() throws SQLException; }
    private static <T> T database(DbCall<T> call) {
        try { return call.run(); }
        catch (SQLException e) {
            // Do not expose query parameters or DB credentials to the GUI.
            Logger.getLogger(SalesController.class.getName()).log(Level.WARNING, "Database operation failed; SQLState: {0}", e.getSQLState());
            throw new IllegalStateException("Database operation failed. Check connection, schema and database logs.", e);
        }
    }
    private Person requireLogin() { if (currentUser == null) throw new IllegalStateException("Please log in first"); return currentUser; }
    private void requireAdmin() { if (!(requireLogin() instanceof Admin)) throw new SecurityException("Administrator access required"); }
    private Order requireCustomer() { if (!(requireLogin() instanceof Customer)) throw new SecurityException("Customer access required"); return cart; }
    private Integer historyOwner() { Person p = requireLogin(); return p instanceof Admin ? null : p.getUserId(); }
    @Override public Person login(String username, char[] password) {
        // A new attempt always ends any previous session.
        logout();
        if (clock.millis() < lockedUntil) throw new IllegalStateException("Too many failed attempts. Wait 30 seconds before trying again.");
        if (username == null || username.isBlank() || username.strip().length() > 100 || password == null || password.length == 0 || password.length > 1024) {
            failedLogin(); return null;
        }
        Person p = database(() -> dao.authenticateUser(username.strip(), password)); // Never trim password.
        if (p == null) { failedLogin(); return null; }
        failures = 0; lockedUntil = 0;
        currentUser = p; cart = p instanceof Customer ? new Order(p.getUserId()) : null;
        return p;
    }
    /** Public registration is available only before login, and never accepts a role. */
    @Override public void registerCustomer(String username, String fullName, String email, String address, char[] password) {
        if (currentUser != null) throw new IllegalStateException("Log out before registering a new account");
        String u = registrationText(username, 100, "Username");
        if (!u.matches("[A-Za-z0-9][A-Za-z0-9._@+-]{2,99}"))
            throw new IllegalArgumentException("Username must be 3–100 characters (letters, digits, . _ @ + -)");
        String n = registrationText(fullName, 100, "Full name");
        String e = registrationText(email, 100, "Email");
        if (!e.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) throw new IllegalArgumentException("Enter a valid email address");
        String a = registrationText(address, 255, "Shipping address");
        if (password == null || password.length < 12 || password.length > 1024)
            throw new IllegalArgumentException("Password must be 12–1024 characters");
        boolean nonBlank = false;
        for (char c : password) if (!Character.isWhitespace(c)) { nonBlank = true; break; }
        if (!nonBlank) throw new IllegalArgumentException("Password cannot be blank");
        if (!database(() -> dao.registerCustomer(u,n,e,a,password)))
            throw new IllegalArgumentException("Username is already taken. Choose another one.");
        // No implicit login: the new customer must authenticate normally.
    }
    private static String registrationText(String value, int max, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
        String text = value.strip();
        if (text.length() > max || text.codePoints().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException(field + " contains invalid characters or is too long");
        return text;
    }
    private void failedLogin() { if (++failures >= 5) { failures = 0; lockedUntil = clock.millis() + 30_000; } }
    @Override public void logout() { currentUser = null; cart = null; }
    @Override public List<Product> getAllProducts() { return searchProducts(""); }
    @Override public List<Product> searchProducts(String keyword) {
        boolean admin = requireLogin() instanceof Admin;
        String term = keyword == null ? "" : keyword.strip();
        if (term.length() > 150) throw new IllegalArgumentException("Search term is too long");
        return database(() -> dao.searchProducts(term, admin));
    }
    @Override public void addProduct(String name, String category, BigDecimal price, int stock) {
        requireAdmin(); Product p = new Product(0, name, category, price, stock);
        database(() -> { dao.insertProduct(p); return null; });
    }
    @Override public void editProduct(int id, String name, String category, BigDecimal price) {
        requireAdmin(); if (id <= 0) throw new IllegalArgumentException("Invalid product ID");
        Product p = new Product(id,name,category,price,0);
        database(() -> { dao.updateProduct(p); return null; });
    }
    @Override public void changeStock(int id, int amount) {
        requireAdmin(); if (id <= 0 || amount == 0) throw new IllegalArgumentException("Enter a valid non-zero stock change");
        database(() -> { dao.changeStock(id,amount); return null; });
    }
    @Override public void setProductActive(int id, boolean active) {
        requireAdmin(); if (id <= 0) throw new IllegalArgumentException("Invalid product ID");
        database(() -> { dao.setActive(id,active); return null; });
    }
    private Product requireProduct(int id) {
        Product p = database(() -> dao.findProduct(id));
        if (p == null || !p.isActive()) throw new IllegalStateException("Product is no longer available");
        return p;
    }
    @Override public void addToCart(int id, int quantity) {
        Order order = requireCustomer();
        if (quantity <= 0) throw new IllegalArgumentException("Quantity must be positive");
        Product p = requireProduct(id);
        int existing = order.getItems().stream().filter(i -> i.getProduct().getProductId() == id).mapToInt(OrderItem::getQuantity).findFirst().orElse(0);
        long total = (long) existing + quantity;
        if (total > p.getStockQuantity()) throw new IllegalStateException("Requested cart quantity exceeds available stock");
        order.changeQuantity(p,(int) total);
    }
    @Override public void changeCartQuantity(int id, int quantity) {
        Order order = requireCustomer(); if (quantity <= 0) throw new IllegalArgumentException("Quantity must be positive; use Remove to delete a line");
        Product p = requireProduct(id);
        if (quantity > p.getStockQuantity()) throw new IllegalStateException("Insufficient stock");
        order.changeQuantity(p,quantity);
    }
    @Override public void removeFromCart(int id) { requireCustomer().removeItem(id); }
    @Override public List<OrderItem> getCartItems() { return requireCustomer().getItems(); }
    @Override public BigDecimal getCartSubtotal() { return requireCustomer().calculateTotal(); }
    @Override public int getCartDiscount() { return requireCustomer().automaticDiscount(); }
    @Override public BigDecimal getCartTotal() { Order o = requireCustomer(); return o.calculateTotal(o.automaticDiscount()); }
    @Override public int placeOrder() {
        Order order = requireCustomer();
        if (order.getItems().isEmpty()) throw new IllegalStateException("Cart is empty");
        if (order.calculateTotal().compareTo(new BigDecimal("9999999999.99")) > 0) throw new IllegalArgumentException("Order exceeds maximum amount");
        // DAO repeats validation against locked database rows and recalculates the total.
        int id = database(() -> dao.createOrder(currentUser.getUserId(),order.getItems()));
        cart = new Order(currentUser.getUserId()); // Reset only after success.
        return id;
    }
    @Override public List<Order.Summary> getOrderHistory() { Integer owner=historyOwner(); return database(() -> dao.getOrderHistory(owner)); }
    @Override public List<Order.Line> getOrderDetails(int id) { Integer owner=historyOwner(); return database(() -> dao.getOrderDetails(id,owner)); }
    @Override public void cancelOrder(int id) { Integer owner=historyOwner(); database(() -> { dao.cancelOrder(id,owner); return null; }); }
    @Override public void completeOrder(int id) { requireAdmin(); database(() -> { dao.completeOrder(id); return null; }); }
}
