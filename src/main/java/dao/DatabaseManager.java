package dao;

import model.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.sql.*;
import java.util.*;

/** Raw SQL/JDBC persistence; no ORM or framework. */
public final class DatabaseManager implements ISalesDAO {
    private final String url, user, password;
    // Valid-format dummy hash for comparable work on nonexistent accounts.
    private static final String DUMMY_HASH = "pbkdf2_sha256$600000$AAAAAAAAAAAAAAAAAAAAAA==$AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";
    public DatabaseManager() {
        this(System.getenv().getOrDefault("DB_URL", "jdbc:postgresql://localhost:5432/online_sales_fixed"),
             System.getenv("DB_USER"), System.getenv("DB_PASSWORD"));
    }
    public DatabaseManager(String url, String user, String password) {
        this.url = Objects.requireNonNull(url);
        this.user = user; this.password = password;
    }
    private Connection getConnection() throws SQLException {
        if (user == null || user.isBlank() || password == null || password.isBlank())
            throw new SQLException("DB_USER and DB_PASSWORD must be configured");
        Properties p = new Properties();
        p.setProperty("user", user); p.setProperty("password", password);
        p.setProperty("connectTimeout", "10"); p.setProperty("socketTimeout", "30");
        return DriverManager.getConnection(url, p);
    }
    private static String hashPassword(char[] password) throws SQLException {
        byte[] salt = new byte[16]; new java.security.SecureRandom().nextBytes(salt);
        PBEKeySpec spec = new PBEKeySpec(password, salt, 600000, 256);
        byte[] derived = null;
        try {
            derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return "pbkdf2_sha256$600000$" + Base64.getEncoder().encodeToString(salt) + "$" + Base64.getEncoder().encodeToString(derived);
        } catch (GeneralSecurityException e) { throw new SQLException("Password hashing unavailable", e); }
        finally { spec.clearPassword(); if (derived != null) Arrays.fill(derived, (byte) 0); }
    }
    @Override public boolean registerCustomer(String username, String fullName, String email, String address, char[] password) throws SQLException {
        // role is deliberately omitted: the database defaults it to CUSTOMER.
        // The app role has INSERT privileges only on these five columns.
        String sql = "INSERT INTO users(username,password_hash,full_name,email,shipping_address) VALUES (?,?,?,?,?) ON CONFLICT (username) DO NOTHING";
        String hash = hashPassword(password);
        try (Connection c = getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1,username); s.setString(2,hash); s.setString(3,fullName); s.setString(4,email); s.setString(5,address);
            return s.executeUpdate() == 1;
        }
    }
    private static boolean verifyPassword(char[] password, String encoded) {
        PBEKeySpec spec = null;
        byte[] derived = null;
        try {
            String[] p = encoded.split("\\$", -1);
            if (p.length != 4 || !p[0].equals("pbkdf2_sha256")) return false;
            int rounds = Integer.parseInt(p[1]);
            byte[] salt = Base64.getDecoder().decode(p[2]);
            byte[] expected = Base64.getDecoder().decode(p[3]);
            if (rounds < 600000 || rounds > 2000000 || salt.length < 16 || expected.length != 32) return false;
            spec = new PBEKeySpec(password, salt, rounds, 256);
            derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return MessageDigest.isEqual(expected, derived);
        } catch (GeneralSecurityException | IllegalArgumentException e) { return false; }
        finally { if (spec != null) spec.clearPassword(); if (derived != null) Arrays.fill(derived, (byte) 0); }
    }
    @Override public Person authenticateUser(String username, char[] password) throws SQLException {
        String sql = "SELECT user_id, username, full_name, email, role, department, shipping_address, password_hash FROM users WHERE username = ?";
        try (Connection c = getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, username);
            try (ResultSet r = s.executeQuery()) {
                if (!r.next()) { verifyPassword(password, DUMMY_HASH); return null; }
                if (!verifyPassword(password, r.getString("password_hash"))) return null;
                int id = r.getInt("user_id"); String name = r.getString("full_name"), email = r.getString("email");
                return switch (r.getString("role")) {
                    case "ADMIN" -> new Admin(id, username, name, email, r.getString("department"));
                    case "CUSTOMER" -> new Customer(id, username, name, email, r.getString("shipping_address"));
                    default -> null;
                };
            }
        }
    }
    private static Product readProduct(ResultSet r) throws SQLException {
        return new Product(r.getInt("product_id"), r.getString("product_name"), r.getString("category"),
                r.getBigDecimal("price"), r.getInt("stock_quantity"), r.getBoolean("active"));
    }
    @Override public List<Product> searchProducts(String keyword, boolean includeInactive) throws SQLException {
        String sql = "SELECT * FROM products WHERE (? OR active) AND (position(lower(?) in lower(product_name)) > 0 OR position(lower(?) in lower(category)) > 0 OR ? = '') ORDER BY product_id";
        try (Connection c = getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setBoolean(1, includeInactive); s.setString(2, keyword); s.setString(3, keyword); s.setString(4, keyword);
            try (ResultSet r = s.executeQuery()) { List<Product> list = new ArrayList<>(); while (r.next()) list.add(readProduct(r)); return List.copyOf(list); }
        }
    }
    @Override public Product findProduct(int productId) throws SQLException {
        try (Connection c = getConnection(); PreparedStatement s = c.prepareStatement("SELECT * FROM products WHERE product_id = ?")) {
            s.setInt(1, productId); try (ResultSet r = s.executeQuery()) { return r.next() ? readProduct(r) : null; }
        }
    }
    @Override public void insertProduct(Product p) throws SQLException {
        try (Connection c = getConnection(); PreparedStatement s = c.prepareStatement("INSERT INTO products(product_name,category,price,stock_quantity) VALUES (?,?,?,?)")) {
            s.setString(1,p.getProductName()); s.setString(2,p.getCategory()); s.setBigDecimal(3,p.getPrice()); s.setInt(4,p.getStockQuantity()); s.executeUpdate();
        }
    }
    @Override public void updateProduct(Product p) throws SQLException {
        // Never overwrite stock using a stale UI value.
        try (Connection c = getConnection(); PreparedStatement s = c.prepareStatement("UPDATE products SET product_name=?,category=?,price=? WHERE product_id=?")) {
            s.setString(1,p.getProductName()); s.setString(2,p.getCategory()); s.setBigDecimal(3,p.getPrice()); s.setInt(4,p.getProductId()); requireOne(s.executeUpdate(), "Product not found");
        }
    }
    @Override public void changeStock(int id, int amount) throws SQLException {
        try (Connection c = getConnection(); PreparedStatement s = c.prepareStatement("UPDATE products SET stock_quantity=stock_quantity+? WHERE product_id=? AND stock_quantity::bigint+? BETWEEN 0 AND 2147483647")) {
            s.setInt(1,amount); s.setInt(2,id); s.setInt(3,amount); requireOne(s.executeUpdate(), "Invalid stock adjustment or product not found");
        }
    }
    @Override public void setActive(int id, boolean active) throws SQLException {
        try (Connection c = getConnection(); PreparedStatement s = c.prepareStatement("UPDATE products SET active=? WHERE product_id=?")) {
            s.setBoolean(1,active); s.setInt(2,id); requireOne(s.executeUpdate(), "Product not found");
        }
    }
    private static void requireOne(int count, String message) { if (count != 1) throw new IllegalStateException(message); }
    private static void rollback(Connection c, Throwable original) { try { c.rollback(); } catch (SQLException ex) { original.addSuppressed(ex); } }
    @Override public int createOrder(int customerId, List<OrderItem> items) throws SQLException {
        if (items == null || items.isEmpty()) throw new IllegalArgumentException("Cart is empty");
        // Sort locks by product ID to reduce deadlock risk; reject duplicate lines.
        TreeMap<Integer, OrderItem> sorted = new TreeMap<>();
        for (OrderItem item : items) if (sorted.put(item.getProduct().getProductId(), item) != null) throw new IllegalArgumentException("Duplicate cart item");
        try (Connection c = getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement s = c.prepareStatement("SELECT 1 FROM users WHERE user_id=? AND role='CUSTOMER'")) {
                    s.setInt(1,customerId); try (ResultSet r = s.executeQuery()) { if (!r.next()) throw new IllegalStateException("Customer account required"); }
                }
                Order checked = new Order(customerId);
                try (PreparedStatement lock = c.prepareStatement("SELECT * FROM products WHERE product_id=? FOR UPDATE")) {
                    for (var entry : sorted.entrySet()) {
                        lock.setInt(1, entry.getKey());
                        try (ResultSet r = lock.executeQuery()) {
                            if (!r.next()) throw new IllegalStateException("Product no longer exists");
                            Product p = readProduct(r); OrderItem item = entry.getValue();
                            if (!p.isActive() || item.getQuantity() > p.getStockQuantity()) throw new IllegalStateException("Insufficient stock or unavailable product: " + p.getProductName());
                            if (p.getPrice().compareTo(item.getUnitPrice()) != 0) throw new IllegalStateException("Price changed for " + p.getProductName() + ". Update its cart quantity to accept the new price.");
                            checked.addItem(new OrderItem(p,item.getQuantity()));
                        }
                    }
                }
                int discount = checked.automaticDiscount(); int orderId;
                try (PreparedStatement s = c.prepareStatement("INSERT INTO orders(customer_id,subtotal,discount_percent,total_amount,status) VALUES (?,?,?,?,'PENDING') RETURNING order_id")) {
                    s.setInt(1,customerId); s.setBigDecimal(2,checked.calculateTotal()); s.setInt(3,discount); s.setBigDecimal(4,checked.calculateTotal(discount));
                    try (ResultSet r = s.executeQuery()) { if (!r.next()) throw new SQLException("Order ID not returned"); orderId = r.getInt(1); }
                }
                try (PreparedStatement line = c.prepareStatement("INSERT INTO order_items(order_id,product_id,product_name,quantity,unit_price) VALUES (?,?,?,?,?)");
                     PreparedStatement stock = c.prepareStatement("UPDATE products SET stock_quantity=stock_quantity-? WHERE product_id=? AND active AND stock_quantity>=?")) {
                    for (OrderItem i : checked.getItems()) {
                        Product p = i.getProduct(); int qty = i.getQuantity();
                        stock.setInt(1,qty); stock.setInt(2,p.getProductId()); stock.setInt(3,qty);
                        requireOne(stock.executeUpdate(), "Insufficient stock: " + p.getProductName());
                        line.setInt(1,orderId); line.setInt(2,p.getProductId()); line.setString(3,p.getProductName()); line.setInt(4,qty); line.setBigDecimal(5,i.getUnitPrice());
                        requireOne(line.executeUpdate(), "Could not save order line");
                    }
                }
                c.commit(); return orderId;
            } catch (SQLException | RuntimeException e) { rollback(c,e); throw e; }
        }
    }
    @Override public List<Order.Summary> getOrderHistory(Integer customerId) throws SQLException {
        String sql = "SELECT o.*, u.full_name FROM orders o JOIN users u ON o.customer_id=u.user_id" + (customerId == null ? "" : " WHERE o.customer_id=?") + " ORDER BY o.order_id DESC";
        try (Connection c = getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            if (customerId != null) s.setInt(1,customerId);
            try (ResultSet r = s.executeQuery()) {
                List<Order.Summary> list = new ArrayList<>(); while (r.next()) list.add(new Order.Summary(r.getInt("order_id"),r.getInt("customer_id"),r.getString("full_name"),r.getObject("order_date",java.time.LocalDateTime.class),r.getBigDecimal("subtotal"),r.getInt("discount_percent"),r.getBigDecimal("total_amount"),Order.Status.valueOf(r.getString("status")))); return List.copyOf(list);
            }
        }
    }
    @Override public List<Order.Line> getOrderDetails(int orderId, Integer customerId) throws SQLException {
        String sql = "SELECT i.product_id,i.product_name,i.quantity,i.unit_price FROM order_items i JOIN orders o ON i.order_id=o.order_id WHERE o.order_id=?" + (customerId == null ? "" : " AND o.customer_id=?") + " ORDER BY i.item_id";
        try (Connection c = getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setInt(1,orderId); if (customerId != null) s.setInt(2,customerId);
            try (ResultSet r = s.executeQuery()) { List<Order.Line> list = new ArrayList<>(); while (r.next()) list.add(new Order.Line(r.getInt(1),r.getString(2),r.getInt(3),r.getBigDecimal(4))); if (list.isEmpty()) throw new IllegalStateException("Order not found or access denied"); return List.copyOf(list); }
        }
    }
    @Override public void cancelOrder(int orderId, Integer customerId) throws SQLException {
        try (Connection c = getConnection()) {
            c.setAutoCommit(false);
            try {
                String sql = "UPDATE orders SET status='CANCELLED' WHERE order_id=? AND status='PENDING'" + (customerId == null ? "" : " AND customer_id=?");
                try (PreparedStatement s = c.prepareStatement(sql)) { s.setInt(1,orderId); if(customerId != null)s.setInt(2,customerId); requireOne(s.executeUpdate(),"Only accessible pending orders can be cancelled"); }
                try (PreparedStatement s = c.prepareStatement("SELECT product_id,quantity FROM order_items WHERE order_id=? ORDER BY product_id");
                     PreparedStatement update = c.prepareStatement("UPDATE products SET stock_quantity=stock_quantity+? WHERE product_id=? AND stock_quantity::bigint+?<=2147483647")) {
                    s.setInt(1,orderId); try (ResultSet r = s.executeQuery()) { while(r.next()) { int qty=r.getInt(2); update.setInt(1,qty); update.setInt(2,r.getInt(1)); update.setInt(3,qty); requireOne(update.executeUpdate(),"Cannot restore stock"); } }
                }
                c.commit();
            } catch (SQLException | RuntimeException e) { rollback(c,e); throw e; }
        }
    }
    @Override public void completeOrder(int id) throws SQLException {
        try (Connection c = getConnection(); PreparedStatement s = c.prepareStatement("UPDATE orders SET status='COMPLETED' WHERE order_id=? AND status='PENDING'")) {
            s.setInt(1,id); requireOne(s.executeUpdate(),"Only pending orders can be completed");
        }
    }
}
