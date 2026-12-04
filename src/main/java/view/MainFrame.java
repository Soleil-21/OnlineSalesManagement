package view;

import controller.ISalesService;
import controller.SalesController;
import dao.DatabaseManager;
import model.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.time.format.DateTimeFormatter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;

/** Presentation only: business rules and current session are owned by ISalesService. */
public final class MainFrame extends JFrame {
    private final ISalesService service;
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final JTextField username = new JTextField(22), search = new JTextField(24);
    private final JPasswordField password = new JPasswordField(22);
    private final JTextField registerUsername = new JTextField(24), registerName = new JTextField(24),
            registerEmail = new JTextField(24), registerAddress = new JTextField(24);
    private final JPasswordField registerPassword = new JPasswordField(24), confirmPassword = new JPasswordField(24);
    private final JLabel userInfo = new JLabel(), total = new JLabel(), statistics = new JLabel();
    private final JTabbedPane tabs = new JTabbedPane();
    private final JPanel adminControls = new JPanel(new FlowLayout(FlowLayout.LEFT));
    private final JPanel orderPanel = new JPanel(new BorderLayout(8,8));
    private final JButton complete = new JButton("Mark completed");
    private final DefaultTableModel productModel = tableModel("ID","Product","Category","Price ($)","Stock","Active");
    private final DefaultTableModel cartModel = tableModel("ID","Product","Unit price ($)","Quantity","Subtotal ($)");
    private final DefaultTableModel historyModel = tableModel("Order ID","Customer","Date","Subtotal ($)","Discount %","Total ($)","Status");
    private final JTable products = new JTable(productModel), cart = new JTable(cartModel), history = new JTable(historyModel);
    private final JComboBox<Product> productChoice = new JComboBox<>();
    private final JSpinner quantity = new JSpinner(new SpinnerNumberModel(1,1,Integer.MAX_VALUE,1));
    private final JTextField orderSearch = new JTextField(17);
    private List<Order.Summary> historyRows = List.of();
    private List<Product> catalog = List.of();
    private Person displayedUser;

    public MainFrame(ISalesService service) {
        super("Online Sales Management System | VGU");
        this.service = java.util.Objects.requireNonNull(service);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); setSize(1100,680); setMinimumSize(new Dimension(850,520));
        root.add(createLoginPanel(),"LOGIN"); root.add(createRegistrationPanel(),"REGISTER"); root.add(createDashboard(),"DASHBOARD"); setContentPane(root);
        cards.show(root,"LOGIN"); setLocationRelativeTo(null);
        for (JTable t : List.of(products,cart,history)) { t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); t.setAutoCreateRowSorter(true); t.setRowHeight(25); }
    }
    private static DefaultTableModel tableModel(String... columns) {
        return new DefaultTableModel(columns,0) { @Override public boolean isCellEditable(int r,int c) { return false; } };
    }
    private static JPanel bordered(JPanel p) { p.setBorder(BorderFactory.createEmptyBorder(14,14,14,14)); return p; }
    private static JButton button(String label,Runnable action) { JButton b=new JButton(label); b.addActionListener(e->action.run()); return b; }
    private JPanel createLoginPanel() {
        JPanel panel=new JPanel(new GridBagLayout()); GridBagConstraints g=new GridBagConstraints();
        g.insets=new Insets(8,8,8,8); g.fill=GridBagConstraints.HORIZONTAL;
        JLabel heading=new JLabel("ONLINE SALES MANAGEMENT",SwingConstants.CENTER); heading.setFont(heading.getFont().deriveFont(Font.BOLD,23f));
        g.gridx=0;g.gridy=0;g.gridwidth=2;panel.add(heading,g);g.gridwidth=1;
        g.gridy=1;panel.add(new JLabel("Username:"),g);g.gridx=1;panel.add(username,g);
        g.gridx=0;g.gridy=2;panel.add(new JLabel("Password:"),g);g.gridx=1;panel.add(password,g);
        g.gridx=0;g.gridy=3;g.gridwidth=2;panel.add(button("Login",this::handleLogin),g);
        g.gridy=4;panel.add(new JLabel("New customer? Create an account to start shopping.",SwingConstants.CENTER),g);
        g.gridy=5;panel.add(button("Create new account",this::showRegistration),g);
        password.addActionListener(e->handleLogin()); return panel;
    }
    private JPanel createRegistrationPanel() {
        JPanel panel = new JPanel(new GridBagLayout()); GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6,8,6,8); g.fill = GridBagConstraints.HORIZONTAL;
        JLabel heading = new JLabel("CREATE CUSTOMER ACCOUNT",SwingConstants.CENTER);
        heading.setFont(heading.getFont().deriveFont(Font.BOLD,23f));
        g.gridx=0;g.gridy=0;g.gridwidth=2;panel.add(heading,g);
        g.gridy=1;panel.add(new JLabel("All fields required. New accounts are customers.",SwingConstants.CENTER),g);
        String[] labels={"Username:","Full name:","Email:","Shipping address:","Password (12+ characters):","Confirm password:"};
        JTextField[] fields={registerUsername,registerName,registerEmail,registerAddress,registerPassword,confirmPassword};
        g.gridwidth=1;
        for(int i=0;i<labels.length;i++){g.gridy=i+2;g.gridx=0;panel.add(new JLabel(labels[i]),g);g.gridx=1;panel.add(fields[i],g);}
        g.gridx=0;g.gridy=8;g.gridwidth=2;panel.add(button("Register",this::handleRegistration),g);
        g.gridy=9;panel.add(button("Back to login",()->{clearRegistration();cards.show(root,"LOGIN");}),g);
        confirmPassword.addActionListener(e->handleRegistration());return panel;
    }
    private void clearRegistration(){registerUsername.setText("");registerName.setText("");registerEmail.setText("");registerAddress.setText("");registerPassword.setText("");confirmPassword.setText("");}
    private void showRegistration(){clearRegistration();password.setText("");cards.show(root,"REGISTER");registerUsername.requestFocusInWindow();}
    private void handleRegistration(){
        String u=registerUsername.getText(),n=registerName.getText(),e=registerEmail.getText(),a=registerAddress.getText();
        char[] pw=registerPassword.getPassword(),confirmation=confirmPassword.getPassword();
        registerPassword.setText("");confirmPassword.setText("");
        boolean match=Arrays.equals(pw,confirmation);Arrays.fill(confirmation,'\0');
        if(!match){Arrays.fill(pw,'\0');message("Passwords do not match");return;}
        runTask(()->{try{service.registerCustomer(u,n,e,a,pw);return null;}finally{Arrays.fill(pw,'\0');}},v->{
            clearRegistration();username.setText(u.strip());password.setText("");cards.show(root,"LOGIN");message("Account created successfully. Log in to start shopping.");password.requestFocusInWindow();
        });
    }
    private JPanel createDashboard() {
        JPanel dashboard=new JPanel(new BorderLayout()); JPanel header=bordered(new JPanel(new BorderLayout()));
        userInfo.setFont(userInfo.getFont().deriveFont(Font.BOLD)); header.add(userInfo,BorderLayout.CENTER); header.add(button("Logout",this::handleLogout),BorderLayout.EAST);
        tabs.addTab("Product Catalog & Management",createProductPanel());
        tabs.addTab("Shopping Cart",createOrderPanel()); tabs.addTab("Order History",createHistoryPanel());
        dashboard.add(header,BorderLayout.NORTH);dashboard.add(tabs,BorderLayout.CENTER);return dashboard;
    }
    private JPanel createProductPanel() {
        JPanel p=bordered(new JPanel(new BorderLayout(8,8))); JPanel bar=new JPanel(new FlowLayout(FlowLayout.LEFT));
        bar.add(new JLabel("Search:"));bar.add(search);bar.add(button("Search",()->loadCatalog(search.getText())));
        bar.add(button("Show all",()->{search.setText("");loadCatalog("");})); search.addActionListener(e->loadCatalog(search.getText()));
        adminControls.add(button("Add product",()->editProduct(false)));adminControls.add(button("Edit selected",()->editProduct(true)));
        adminControls.add(button("Adjust stock",this::adjustStock));adminControls.add(button("Archive / Restore",this::toggleActive));
        p.add(bar,BorderLayout.NORTH);p.add(new JScrollPane(products),BorderLayout.CENTER);p.add(adminControls,BorderLayout.SOUTH);return p;
    }
    private JPanel createOrderPanel() {
        bordered(orderPanel); JPanel bar=new JPanel(new FlowLayout(FlowLayout.LEFT));
        bar.add(new JLabel("Product:"));bar.add(productChoice);bar.add(new JLabel("Quantity:"));bar.add(quantity);
        bar.add(button("Add to cart",()->{
            Product p=(Product)productChoice.getSelectedItem(); if(p==null){message("Choose a product first");return;}
            int q=(Integer)quantity.getValue();runTask(()->{service.addToCart(p.getProductId(),q);return null;},v->refreshCart());
        }));
        JPanel bottom=new JPanel(new BorderLayout()); JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(button("Change quantity",this::changeQuantity));actions.add(button("Remove selected",this::removeSelected));actions.add(button("Place order",this::placeOrder));
        total.setBorder(BorderFactory.createEmptyBorder(8,0,8,0)); bottom.add(total,BorderLayout.NORTH);bottom.add(actions,BorderLayout.SOUTH);
        orderPanel.add(bar,BorderLayout.NORTH);orderPanel.add(new JScrollPane(cart),BorderLayout.CENTER);orderPanel.add(bottom,BorderLayout.SOUTH);return orderPanel;
    }
    private JPanel createHistoryPanel() {
        JPanel p=bordered(new JPanel(new BorderLayout(8,8))); JPanel top=new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(button("Refresh",this::loadHistory));top.add(new JLabel("Find ID / name / status:"));top.add(orderSearch);top.add(button("Filter",this::renderHistory));
        orderSearch.addActionListener(e->renderHistory());
        JPanel bottom=new JPanel(new BorderLayout()); JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(button("View details",()->showDetails(false)));actions.add(button("Export invoice PDF",()->showDetails(true)));actions.add(button("Cancel pending",this::cancelOrder));
        complete.addActionListener(e->completeOrder());actions.add(complete); bottom.add(statistics,BorderLayout.NORTH);bottom.add(actions,BorderLayout.SOUTH);
        p.add(top,BorderLayout.NORTH);p.add(new JScrollPane(history),BorderLayout.CENTER);p.add(bottom,BorderLayout.SOUTH);return p;
    }
    private void handleLogin() {
        String u=username.getText(); char[] pw=password.getPassword();password.setText("");
        runTask(()->{try{return service.login(u,pw);}finally{Arrays.fill(pw,'\0');}},person->{
            if(person==null){message("Invalid username or password");return;}
            displayedUser=person;userInfo.setText(person.getContactInfo()+" | "+person.getRoleDescription());
            boolean admin=person instanceof Admin;adminControls.setVisible(admin);complete.setVisible(admin);tabs.setEnabledAt(1,!admin);tabs.setSelectedIndex(0);
            search.setText("");orderSearch.setText("");cards.show(root,"DASHBOARD");if(!admin)refreshCart();loadCatalog("");loadHistory();
        });
    }
    private void handleLogout() {
        service.logout();displayedUser=null;userInfo.setText("");username.setText("");password.setText("");search.setText("");orderSearch.setText("");
        catalog=List.of();historyRows=List.of();productModel.setRowCount(0);cartModel.setRowCount(0);historyModel.setRowCount(0);productChoice.removeAllItems();total.setText("");statistics.setText("");cards.show(root,"LOGIN");
    }
    private void loadCatalog(String term) {
        runTask(()->service.searchProducts(term),list->{catalog=list;productModel.setRowCount(0);productChoice.removeAllItems();
            for(Product p:list){productModel.addRow(new Object[]{p.getProductId(),p.getProductName(),p.getCategory(),p.getPrice(),p.getStockQuantity(),p.isActive()});if(p.isActive()&&p.getStockQuantity()>0)productChoice.addItem(p);} });
    }
    private Integer selectedId(JTable t) { int row=t.getSelectedRow();if(row<0){message("Select a row first");return null;}return (Integer)t.getModel().getValueAt(t.convertRowIndexToModel(row),0); }
    private Product selectedProduct() { Integer id=selectedId(products);if(id==null)return null;return catalog.stream().filter(p->p.getProductId()==id).findFirst().orElse(null); }
    private void editProduct(boolean edit) {
        Product p=edit?selectedProduct():null;if(edit&&p==null)return;
        JTextField name=new JTextField(edit?p.getProductName():""), cat=new JTextField(edit?p.getCategory():""), price=new JTextField(edit?p.getPrice().toPlainString():""), stock=new JTextField("0");
        JPanel form=new JPanel(new GridLayout(0,2,6,6));form.add(new JLabel("Product name"));form.add(name);form.add(new JLabel("Category"));form.add(cat);form.add(new JLabel("Price (USD)"));form.add(price);
        if(!edit){form.add(new JLabel("Initial stock"));form.add(stock);}
        if(JOptionPane.showConfirmDialog(this,form,edit?"Edit product":"Add product",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
        try { BigDecimal amount=new BigDecimal(price.getText().strip());int q=edit?0:Integer.parseInt(stock.getText().strip());String n=name.getText(),c=cat.getText();
            runTask(()->{if(edit)service.editProduct(p.getProductId(),n,c,amount);else service.addProduct(n,c,amount,q);return null;},v->loadCatalog(search.getText()));
        }catch(NumberFormatException e){message("Enter a valid price and integer stock");}
    }
    private void adjustStock() {Product p=selectedProduct();if(p==null)return;String input=JOptionPane.showInputDialog(this,"Stock adjustment (+ to restock, - to reduce):","1");if(input==null)return;
        try{int n=Integer.parseInt(input.strip());runTask(()->{service.changeStock(p.getProductId(),n);return null;},v->loadCatalog(search.getText()));}catch(NumberFormatException e){message("Enter a valid integer");}}
    private void toggleActive(){Product p=selectedProduct();if(p==null)return;boolean active=!p.isActive();if(JOptionPane.showConfirmDialog(this,(active?"Restore ":"Archive ")+p.getProductName()+"?","Confirm",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        runTask(()->{service.setProductActive(p.getProductId(),active);return null;},v->loadCatalog(search.getText()));}
    private void refreshCart(){cartModel.setRowCount(0);for(OrderItem i:service.getCartItems()){Product p=i.getProduct();cartModel.addRow(new Object[]{p.getProductId(),p.getProductName(),i.getUnitPrice(),i.getQuantity(),i.getSubTotal()});}
        total.setText("Subtotal: $"+service.getCartSubtotal()+"    |    Automatic discount: "+service.getCartDiscount()+"%    |    Total: $"+service.getCartTotal()+"    (5% from $100; 10% from $200)");}
    private void changeQuantity(){Integer id=selectedId(cart);if(id==null)return;String input=JOptionPane.showInputDialog(this,"New quantity (accepts current product price):");if(input==null)return;
        try{int n=Integer.parseInt(input.strip());runTask(()->{service.changeCartQuantity(id,n);return null;},v->refreshCart());}catch(NumberFormatException e){message("Enter a valid integer");}}
    private void removeSelected(){Integer id=selectedId(cart);if(id!=null){service.removeFromCart(id);refreshCart();}}
    private void placeOrder(){if(JOptionPane.showConfirmDialog(this,"Place this order?","Confirm",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        runTask(service::placeOrder,id->{refreshCart();message("Order #"+id+" placed successfully (PENDING). Stock reserved.");loadCatalog(search.getText());loadHistory();});}
    private void loadHistory(){runTask(service::getOrderHistory,list->{historyRows=list;renderHistory();});}
    private void renderHistory(){historyModel.setRowCount(0);String term=orderSearch.getText().strip().toLowerCase(java.util.Locale.ROOT);int completed=0,pending=0,cancelled=0;BigDecimal sales=new BigDecimal("0.00");
        for(Order.Summary o:historyRows){switch(o.status()){case COMPLETED->{completed++;sales=sales.add(o.totalAmount());}case PENDING->pending++;case CANCELLED->cancelled++;}
            if(!term.isEmpty()&&!(o.orderId()+" "+o.customerName()+" "+o.status()).toLowerCase(java.util.Locale.ROOT).contains(term))continue;
            historyModel.addRow(new Object[]{o.orderId(),o.customerName(),o.orderDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")),o.subtotal(),o.discountPercent(),o.totalAmount(),o.status()});}
        statistics.setText(displayedUser instanceof Admin?"Completed sales: $"+sales+" | Completed: "+completed+" | Pending: "+pending+" | Cancelled: "+cancelled:"");}
    private void cancelOrder(){Integer id=selectedId(history);if(id==null||JOptionPane.showConfirmDialog(this,"Cancel order #"+id+" and restore stock?","Confirm",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        runTask(()->{service.cancelOrder(id);return null;},v->{loadHistory();loadCatalog(search.getText());});}
    private void completeOrder(){Integer id=selectedId(history);if(id==null||JOptionPane.showConfirmDialog(this,"Mark order #"+id+" completed?","Confirm",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        runTask(()->{service.completeOrder(id);return null;},v->loadHistory());}
    private void showDetails(boolean export){Integer id=selectedId(history);if(id==null)return;Order.Summary summary=historyRows.stream().filter(o->o.orderId()==id).findFirst().orElseThrow();
        runTask(()->service.getOrderDetails(id),lines->{StringBuilder b=new StringBuilder("ONLINE SALES - Order #"+id+"\nCustomer: "+summary.customerName()+"\nDate: "+summary.orderDate()+"\nStatus: "+summary.status()+"\n\n");
            for(Order.Line line:lines)b.append(line.productName()).append(" | ").append(line.quantity()).append(" x $").append(line.unitPrice()).append(" = $").append(line.subtotal()).append('\n');
            b.append("\nSubtotal: $").append(summary.subtotal()).append("\nDiscount: ").append(summary.discountPercent()).append("%\nTotal: $").append(summary.totalAmount());
            if(export){JFileChooser chooser=new JFileChooser();chooser.setSelectedFile(new java.io.File("invoice-"+id+".pdf"));if(chooser.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;Path file=chooser.getSelectedFile().toPath();if(!file.toString().toLowerCase(java.util.Locale.ROOT).endsWith(".pdf"))file=Path.of(file+".pdf");
                if(Files.exists(file)&&JOptionPane.showConfirmDialog(this,"Replace existing file?","Confirm",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
                try{writeSimplePdf(file,b.toString());message("PDF saved: "+file.getFileName());}catch(IOException e){message("Could not save PDF");}}
            else{JTextArea details=new JTextArea(b.toString(),18,55);details.setEditable(false);JOptionPane.showMessageDialog(this,new JScrollPane(details),"Order details",JOptionPane.INFORMATION_MESSAGE);}});}
    // Small standalone PDF exporter for ASCII/Latin-transliterated classroom invoices.
    private static void writeSimplePdf(Path path,String text)throws IOException{
        String ascii=java.text.Normalizer.normalize(text,java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","").replace('đ','d').replace('Đ','D').replaceAll("[^\\x20-\\x7E\\n]","?");
        List<String> lines=new ArrayList<>();for(String line:ascii.split("\\n",-1)){while(line.length()>82){lines.add(line.substring(0,82));line=line.substring(82);}lines.add(line);}
        int pages=Math.max(1,(lines.size()+43)/44);List<String> objects=new ArrayList<>();objects.add("<< /Type /Catalog /Pages 2 0 R >>");StringBuilder kids=new StringBuilder();for(int i=0;i<pages;i++)kids.append(4+2*i).append(" 0 R ");objects.add("<< /Type /Pages /Kids ["+kids+"] /Count "+pages+" >>");objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>");
        for(int i=0;i<pages;i++){int content=5+2*i;objects.add("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 3 0 R >> >> /Contents "+content+" 0 R >>");StringBuilder stream=new StringBuilder("BT /F1 11 Tf 42 800 Td 16 TL\n");for(String line:lines.subList(i*44,Math.min(lines.size(),(i+1)*44))){stream.append('(').append(line.replace("\\","\\\\").replace("(","\\(").replace(")","\\)")).append(") Tj T*\n");}stream.append("ET\n");objects.add("<< /Length "+stream.length()+" >>\nstream\n"+stream+"endstream");}
        ByteArrayOutputStream out=new ByteArrayOutputStream();out.write("%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII));List<Integer> offsets=new ArrayList<>();for(int i=0;i<objects.size();i++){offsets.add(out.size());out.write(((i+1)+" 0 obj\n"+objects.get(i)+"\nendobj\n").getBytes(StandardCharsets.US_ASCII));}int xref=out.size();StringBuilder tail=new StringBuilder("xref\n0 "+(objects.size()+1)+"\n0000000000 65535 f \n");for(int offset:offsets)tail.append(String.format(java.util.Locale.ROOT,"%010d 00000 n \n",offset));tail.append("trailer\n<< /Size ").append(objects.size()+1).append(" /Root 1 0 R >>\nstartxref\n").append(xref).append("\n%%EOF\n");out.write(tail.toString().getBytes(StandardCharsets.US_ASCII));Files.write(path,out.toByteArray());
    }
    private void message(String text){JOptionPane.showMessageDialog(this,text);}
    // Modal progress prevents concurrent session changes; JDBC executes off the Swing EDT.
    private <T> void runTask(Callable<T> task,Consumer<T> success){
        JDialog wait=new JDialog(this,"Working",Dialog.ModalityType.APPLICATION_MODAL);wait.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);JProgressBar progress=new JProgressBar();progress.setIndeterminate(true);JPanel p=bordered(new JPanel(new BorderLayout(8,8)));p.add(new JLabel("Processing request..."),BorderLayout.NORTH);p.add(progress,BorderLayout.CENTER);wait.setContentPane(p);wait.setSize(290,100);wait.setLocationRelativeTo(this);
        SwingWorker<T,Void> worker=new SwingWorker<>(){@Override protected T doInBackground()throws Exception{return task.call();}@Override protected void done(){wait.dispose();try{success.accept(get());}catch(InterruptedException e){Thread.currentThread().interrupt();message("Operation interrupted");}catch(ExecutionException e){Throwable cause=e.getCause();message(cause.getMessage()==null?"Operation failed":cause.getMessage());}catch(RuntimeException e){message(e.getMessage()==null?"Operation failed":e.getMessage());}}};worker.execute();wait.setVisible(true);
    }
    public static void main(String[] args){SwingUtilities.invokeLater(()->{try{UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());}catch(Exception ignored){}new MainFrame(new SalesController(new DatabaseManager())).setVisible(true);});}
}
