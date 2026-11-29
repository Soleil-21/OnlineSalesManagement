package dao;

import model.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DatabaseManager {
    private static final String URL = "jdbc:postgresql://localhost:5432/online_sales_db";
    private static final String USER = "postgres";
    private static final String PASSWORD = "21022006"; //

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    // 1. Đăng nhập (Kiểm tra User và trả về Admin hoặc Customer nhờ Đa hình)
    public Person authenticateUser(String username, String password) {
        String sql = "SELECT * FROM users WHERE (username = ? OR email = ?) AND password = ?";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            pstmt.setString(2, username);
            pstmt.setString(3, password);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                int id = rs.getInt("user_id");
                String fullName = rs.getString("full_name");
                String email = rs.getString("email");
                String role = rs.getString("role");
                String address = rs.getString("shipping_address");

                if ("ADMIN".equalsIgnoreCase(role)) {
                    return new Admin(id, username, password, fullName, email, "Sales Management Dept");
                } else {
                    return new Customer(id, username, password, fullName, email, address);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    // 2. Lấy toàn bộ danh sách sản phẩm
    public List<Product> getAllProducts() {
        List<Product> list = new ArrayList<>();
        String sql = "SELECT * FROM products ORDER BY product_id ASC";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Product(
                        rs.getInt("product_id"),
                        rs.getString("product_name"),
                        rs.getString("category"),
                        rs.getDouble("price"),
                        rs.getInt("stock_quantity")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    // 3. Tìm kiếm sản phẩm theo tên hoặc danh mục
    public List<Product> searchProducts(String keyword) {
        List<Product> list = new ArrayList<>();
        String sql = "SELECT * FROM products WHERE LOWER(product_name) LIKE LOWER(?) OR LOWER(category) LIKE LOWER(?) ORDER BY product_id ASC";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            String pattern = "%" + keyword + "%";
            pstmt.setString(1, pattern);
            pstmt.setString(2, pattern);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                list.add(new Product(
                        rs.getInt("product_id"),
                        rs.getString("product_name"),
                        rs.getString("category"),
                        rs.getDouble("price"),
                        rs.getInt("stock_quantity")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    // 4. Thêm sản phẩm mới
    public boolean insertProduct(Product p) {
        String sql = "INSERT INTO products (product_name, category, price, stock_quantity) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, p.getProductName());
            pstmt.setString(2, p.getCategory());
            pstmt.setDouble(3, p.getPrice());
            pstmt.setInt(4, p.getStockQuantity());
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // 5. Tạo đơn hàng mới (Lưu vào bảng orders, order_items và trừ tồn kho bảng products)
    public boolean createOrder(Order order) {
        String insertOrderSql = "INSERT INTO orders (customer_id, total_amount, status) VALUES (?, ?, ?) RETURNING order_id";
        String insertItemSql = "INSERT INTO order_items (order_id, product_id, quantity, unit_price) VALUES (?, ?, ?, ?)";
        String updateStockSql = "UPDATE products SET stock_quantity = stock_quantity - ? WHERE product_id = ?";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false); // Giao dịch an toàn (Transaction)
            try (PreparedStatement orderStmt = conn.prepareStatement(insertOrderSql)) {
                orderStmt.setInt(1, order.getCustomerId());
                orderStmt.setDouble(2, order.getTotalAmount());
                orderStmt.setString(3, order.getStatus());
                ResultSet rs = orderStmt.executeQuery();

                if (rs.next()) {
                    int newOrderId = rs.getInt(1);
                    try (PreparedStatement itemStmt = conn.prepareStatement(insertItemSql);
                         PreparedStatement stockStmt = conn.prepareStatement(updateStockSql)) {
                        for (OrderItem item : order.getItems()) {
                            itemStmt.setInt(1, newOrderId);
                            itemStmt.setInt(2, item.getProduct().getProductId());
                            itemStmt.setInt(3, item.getQuantity());
                            itemStmt.setDouble(4, item.getUnitPrice());
                            itemStmt.addBatch();

                            stockStmt.setInt(1, item.getQuantity());
                            stockStmt.setInt(2, item.getProduct().getProductId());
                            stockStmt.addBatch();
                        }
                        itemStmt.executeBatch();
                        stockStmt.executeBatch();
                    }
                }
                conn.commit();
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                ex.printStackTrace();
                return false;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // 6. Lấy danh sách lịch sử đơn hàng
    public List<String[]> getOrderHistory() {
        List<String[]> history = new ArrayList<>();
        String sql = "SELECT o.order_id, u.full_name, o.order_date, o.total_amount, o.status " +
                "FROM orders o JOIN users u ON o.customer_id = u.user_id ORDER BY o.order_id DESC";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                history.add(new String[]{
                        String.valueOf(rs.getInt("order_id")),
                        rs.getString("full_name"),
                        String.valueOf(rs.getTimestamp("order_date")),
                        String.format("$%.2f", rs.getDouble("total_amount")),
                        rs.getString("status")
                });
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return history;
    }
}