package view;

import controller.ISalesService;
import controller.SalesController;
import model.Order;
import model.OrderItem;
import model.Person;
import model.Product;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class MainFrame extends JFrame {
    private final ISalesService salesController;
    private Person currentUser;
    private Order currentOrder;

    // CardLayout để chuyển giữa màn hình Login và màn hình Chính
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel mainContainer = new JPanel(cardLayout);

    // Các thành phần của Màn hình 1: Login
    private JTextField txtUsername;
    private JPasswordField txtPassword;

    // Các thành phần của Màn hình 2: Product Management
    private JTable tblProducts;
    private DefaultTableModel productTableModel;
    private JTextField txtSearch;
    private JTextField txtProdName, txtProdCategory, txtProdPrice, txtProdStock;
    private JButton btnAddProduct;
    private JLabel lblUserInfo;

    // Các thành phần của Màn hình 3: Create Order (Cart)
    private JComboBox<Product> cbProducts;
    private JTextField txtOrderQty, txtDiscount;
    private JTable tblCart;
    private DefaultTableModel cartTableModel;
    private JLabel lblTotalAmount;

    // Các thành phần của Màn hình 4: Order History
    private JTable tblOrderHistory;
    private DefaultTableModel historyTableModel;

    public MainFrame() {
        this.salesController = new SalesController();
        setTitle("Online Sales Management System - VGU OOP Project");
        setSize(900, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // Khởi tạo giao diện
        mainContainer.add(createLoginPanel(), "LOGIN");
        mainContainer.add(createDashboardPanel(), "DASHBOARD");

        add(mainContainer);
        cardLayout.show(mainContainer, "LOGIN");
    }

    // ================= FIGURE 1: LOGIN INTERFACE =================
    private JPanel createLoginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(new Color(240, 248, 255));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel lblTitle = new JLabel("ONLINE SALES MANAGEMENT LOGIN", SwingConstants.CENTER);
        lblTitle.setFont(new Font("Arial", Font.BOLD, 20));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(lblTitle, gbc);

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("Student Email / Username:"), gbc);

        txtUsername = new JTextField("104240319@student.vgu.edu.vn", 22);
        gbc.gridx = 1; gbc.gridy = 1;
        panel.add(txtUsername, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(new JLabel("Password:"), gbc);

        txtPassword = new JPasswordField("21022006", 22);
        gbc.gridx = 1; gbc.gridy = 2;
        panel.add(txtPassword, gbc);

        JButton btnLogin = new JButton("Login");
        btnLogin.setBackground(new Color(0, 102, 204));
        btnLogin.setForeground(Color.WHITE);
        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2;
        panel.add(btnLogin, gbc);

        JLabel lblHint = new JLabel("Accounts: 104240319@student.vgu.edu.vn | 104240713@student.vgu.edu.vn | 104240400@student.vgu.edu.vn (Pass: 21022006)", SwingConstants.CENTER);
        lblHint.setForeground(Color.GRAY);
        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2;
        panel.add(lblHint, gbc);

        btnLogin.addActionListener(e -> handleLogin());
        return panel;
    }

    private JPanel createDashboardPanel() {
        JPanel dashboard = new JPanel(new BorderLayout());

        // Thanh Top Bar hiển thị thông tin đa hình (Polymorphism getRoleDescription)
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        topBar.setBackground(new Color(225, 235, 245));
        lblUserInfo = new JLabel("Welcome!");
        lblUserInfo.setFont(new Font("Arial", Font.BOLD, 13));
        JButton btnLogout = new JButton("Logout");
        btnLogout.addActionListener(e -> cardLayout.show(mainContainer, "LOGIN"));
        topBar.add(lblUserInfo, BorderLayout.WEST);
        topBar.add(btnLogout, BorderLayout.EAST);

        // 3 Tab tương ứng với Figure 2, Figure 3, Figure 4
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("1. Product Catalog & Management", createProductPanel());
        tabbedPane.addTab("2. Create Customer Order (Cart)", createOrderPanel());
        tabbedPane.addTab("3. Sales & Order History", createHistoryPanel());

        dashboard.add(topBar, BorderLayout.NORTH);
        dashboard.add(tabbedPane, BorderLayout.CENTER);
        return dashboard;
    }

    // ================= FIGURE 2: PRODUCT MANAGEMENT INTERFACE =================
    private JPanel createProductPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Thanh tìm kiếm phía trên
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchPanel.add(new JLabel("Search Keyword:"));
        txtSearch = new JTextField(20);
        JButton btnSearch = new JButton("Search");
        JButton btnRefresh = new JButton("Show All");
        searchPanel.add(txtSearch);
        searchPanel.add(btnSearch);
        searchPanel.add(btnRefresh);

        // Bảng danh sách sản phẩm ở giữa
        productTableModel = new DefaultTableModel(new String[]{"ID", "Product Name", "Category", "Price ($)", "Stock"}, 0);
        tblProducts = new JTable(productTableModel);
        JScrollPane scrollPane = new JScrollPane(tblProducts);

        // Form thêm sản phẩm ở dưới
        JPanel inputPanel = new JPanel(new GridLayout(2, 5, 8, 8));
        inputPanel.setBorder(BorderFactory.createTitledBorder("Add New Product (Admin Only)"));
        txtProdName = new JTextField();
        txtProdCategory = new JTextField();
        txtProdPrice = new JTextField();
        txtProdStock = new JTextField();
        btnAddProduct = new JButton("Input Product");

        inputPanel.add(new JLabel("Product Name:"));
        inputPanel.add(new JLabel("Category:"));
        inputPanel.add(new JLabel("Price ($):"));
        inputPanel.add(new JLabel("Stock Qty:"));
        inputPanel.add(new JLabel("Action:"));

        inputPanel.add(txtProdName);
        inputPanel.add(txtProdCategory);
        inputPanel.add(txtProdPrice);
        inputPanel.add(txtProdStock);
        inputPanel.add(btnAddProduct);

        panel.add(searchPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(inputPanel, BorderLayout.SOUTH);

        // Gắn sự kiện nút bấm
        btnSearch.addActionListener(e -> loadProducts(salesController.searchProducts(txtSearch.getText())));
        btnRefresh.addActionListener(e -> {
            txtSearch.setText("");
            loadProducts(salesController.getAllProducts());
        });
        btnAddProduct.addActionListener(e -> handleAddProduct());

        return panel;
    }

    // ================= FIGURE 3: CREATE ORDER INTERFACE =================
    private JPanel createOrderPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel topSelection = new JPanel(new FlowLayout(FlowLayout.LEFT));
        cbProducts = new JComboBox<>();
        txtOrderQty = new JTextField("1", 5);
        JButton btnAddToCart = new JButton("Add Item to Cart");
        topSelection.add(new JLabel("Select Product:"));
        topSelection.add(cbProducts);
        topSelection.add(new JLabel("Quantity:"));
        topSelection.add(txtOrderQty);
        topSelection.add(btnAddToCart);

        cartTableModel = new DefaultTableModel(new String[]{"Product ID", "Product Name", "Unit Price ($)", "Quantity", "Subtotal ($)"}, 0);
        tblCart = new JTable(cartTableModel);

        JPanel bottomCheckout = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottomCheckout.add(new JLabel("Discount (%):"));
        txtDiscount = new JTextField("0", 5);
        JButton btnApplyDiscount = new JButton("Calculate Total");
        lblTotalAmount = new JLabel("Total: $0.00");
        lblTotalAmount.setFont(new Font("Arial", Font.BOLD, 15));
        JButton btnPlaceOrder = new JButton("Confirm & Place Order");
        btnPlaceOrder.setBackground(new Color(0, 153, 76));
        btnPlaceOrder.setForeground(Color.WHITE);

        bottomCheckout.add(txtDiscount);
        bottomCheckout.add(btnApplyDiscount);
        bottomCheckout.add(Box.createHorizontalStrut(15));
        bottomCheckout.add(lblTotalAmount);
        bottomCheckout.add(Box.createHorizontalStrut(15));
        bottomCheckout.add(btnPlaceOrder);

        panel.add(topSelection, BorderLayout.NORTH);
        panel.add(new JScrollPane(tblCart), BorderLayout.CENTER);
        panel.add(bottomCheckout, BorderLayout.SOUTH);

        btnAddToCart.addActionListener(e -> handleAddToCart());
        btnApplyDiscount.addActionListener(e -> updateOrderTotalDisplay());
        btnPlaceOrder.addActionListener(e -> handlePlaceOrder());

        return panel;
    }

    // ================= FIGURE 4: ORDER HISTORY INTERFACE =================
    private JPanel createHistoryPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnRefreshHistory = new JButton("Refresh Order History");
        topPanel.add(btnRefreshHistory);

        historyTableModel = new DefaultTableModel(new String[]{"Order ID", "Customer Name", "Order Date", "Total Amount", "Status"}, 0);
        tblOrderHistory = new JTable(historyTableModel);

        panel.add(topPanel, BorderLayout.NORTH);
        panel.add(new JScrollPane(tblOrderHistory), BorderLayout.CENTER);

        btnRefreshHistory.addActionListener(e -> loadOrderHistory());
        return panel;
    }

    // ================= CÁC HÀM XỬ LÝ SỰ KIỆN (EVENT HANDLERS) =================
    private void handleLogin() {
        String user = txtUsername.getText();
        String pass = new String(txtPassword.getPassword());
        currentUser = salesController.login(user, pass);

        if (currentUser != null) {
            lblUserInfo.setText("User: " + currentUser.getContactInfo() + " | Role: " + currentUser.getRoleDescription());
            currentOrder = new Order(0, currentUser.getUserId(), null, 0.0, "COMPLETED");
            cartTableModel.setRowCount(0);
            loadProducts(salesController.getAllProducts());
            loadOrderHistory();
            cardLayout.show(mainContainer, "DASHBOARD");
        } else {
            JOptionPane.showMessageDialog(this, "Invalid username or password!", "Login Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadProducts(List<Product> products) {
        productTableModel.setRowCount(0);
        cbProducts.removeAllItems();
        for (Product p : products) {
            productTableModel.addRow(new Object[]{
                    p.getProductId(), p.getProductName(), p.getCategory(), p.getPrice(), p.getStockQuantity()
            });
            cbProducts.addItem(p);
        }
    }

    private void handleAddProduct() {
        try {
            String name = txtProdName.getText().trim();
            String cat = txtProdCategory.getText().trim();
            double price = Double.parseDouble(txtProdPrice.getText().trim());
            int stock = Integer.parseInt(txtProdStock.getText().trim());

            if (salesController.addProduct(name, cat, price, stock)) {
                JOptionPane.showMessageDialog(this, "Product added successfully!");
                txtProdName.setText(""); txtProdCategory.setText("");
                txtProdPrice.setText(""); txtProdStock.setText("");
                loadProducts(salesController.getAllProducts());
            } else {
                JOptionPane.showMessageDialog(this, "Failed to add product. Check inputs!", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Price and Stock must be valid numbers!", "Input Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void handleAddToCart() {
        Product selected = (Product) cbProducts.getSelectedItem();
        if (selected == null) return;
        try {
            int qty = Integer.parseInt(txtOrderQty.getText().trim());
            if (qty <= 0 || qty > selected.getStockQuantity()) {
                JOptionPane.showMessageDialog(this, "Invalid quantity or insufficient stock!");
                return;
            }
            OrderItem item = new OrderItem(0, 0, selected, qty, selected.getPrice());
            currentOrder.addItem(item);
            cartTableModel.addRow(new Object[]{
                    selected.getProductId(), selected.getProductName(), selected.getPrice(), qty, String.format("%.2f", item.getSubTotal())
            });
            updateOrderTotalDisplay();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Quantity must be an integer!");
        }
    }

    private void updateOrderTotalDisplay() {
        try {
            double discount = Double.parseDouble(txtDiscount.getText().trim());
            double finalTotal = (discount > 0) ? currentOrder.calculateTotal(discount) : currentOrder.calculateTotal();
            lblTotalAmount.setText(String.format("Total: $%.2f", finalTotal));
        } catch (NumberFormatException ex) {
            lblTotalAmount.setText(String.format("Total: $%.2f", currentOrder.calculateTotal()));
        }
    }

    private void handlePlaceOrder() {
        if (currentOrder.getItems().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Cart is empty!");
            return;
        }
        updateOrderTotalDisplay();
        if (salesController.placeOrder(currentOrder)) {
            JOptionPane.showMessageDialog(this, "Order placed successfully! Stock updated in PostgreSQL.");
            currentOrder = new Order(0, currentUser.getUserId(), null, 0.0, "COMPLETED");
            cartTableModel.setRowCount(0);
            lblTotalAmount.setText("Total: $0.00");
            loadProducts(salesController.getAllProducts());
            loadOrderHistory();
        } else {
            JOptionPane.showMessageDialog(this, "Failed to place order!", "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadOrderHistory() {
        historyTableModel.setRowCount(0);
        for (String[] row : salesController.getAllOrders()) {
            historyTableModel.addRow(row);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}