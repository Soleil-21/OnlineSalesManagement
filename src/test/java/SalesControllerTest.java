import controller.SalesController;
import dao.ISalesDAO;
import model.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.*;
import java.util.*;

/** Dependency-free tests: run test.bat or test.sh; no DB required. */
public class SalesControllerTest {
    private static int passed;
    private static void check(boolean condition,String label){if(!condition)throw new AssertionError(label);passed++;System.out.println("PASS: "+label);}
    private static void expect(Class<? extends Throwable> type,Runnable call,String label){try{call.run();}catch(Throwable e){check(type.isInstance(e),label+" ("+e.getClass().getSimpleName()+")");return;}throw new AssertionError("Expected failure: "+label);}
    private static BigDecimal money(String n){return new BigDecimal(n);}
    private static class MutableClock extends Clock {
        private Instant now=Instant.parse("2026-01-01T00:00:00Z");
        public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId z){return this;}public Instant instant(){return now;}
    }
    private static final class FakeDao implements ISalesDAO {
        Product p=new Product(1,"Mouse","Electronics",money("25.50"),10);
        Integer lastOwner; int lastCustomer, placed, inserts; boolean failCheckout, failLogin, includedInactive;
        final Map<String,Customer> registered=new HashMap<>(); final Map<String,char[]> testPasswords=new HashMap<>();
        public boolean registerCustomer(String u,String name,String email,String addr,char[] pw){
            if(Set.of("admin","c1","c2").contains(u)||registered.containsKey(u))return false;
            registered.put(u,new Customer(100+registered.size(),u,name,email,addr));testPasswords.put(u,pw.clone());return true;
        }
        public Person authenticateUser(String u,char[] pw)throws SQLException{if(failLogin)throw new SQLException("offline");if(registered.containsKey(u))return Arrays.equals(pw,testPasswords.get(u))?registered.get(u):null;if(!Arrays.equals(pw,"ok".toCharArray()))return null;return switch(u){case "admin"->new Admin(1,u,"Admin","","Sales");case "c1"->new Customer(2,u,"Customer 1","","");case "c2"->new Customer(3,u,"Customer 2","","");default->null;};}
        public List<Product> searchProducts(String k,boolean inactive){includedInactive=inactive;return List.of(p.copy());}
        public Product findProduct(int id){return id==1?p.copy():null;}
        public void insertProduct(Product x){inserts++;}public void updateProduct(Product x){}public void changeStock(int id,int amount){}public void setActive(int id,boolean active){}
        public int createOrder(int id,List<OrderItem> items){if(failCheckout)throw new IllegalStateException("Stock changed");lastCustomer=id;placed++;return 42;}
        public List<Order.Summary> getOrderHistory(Integer owner){lastOwner=owner;return List.of();}
        public List<Order.Line> getOrderDetails(int id,Integer owner){lastOwner=owner;return List.of();}
        public void cancelOrder(int id,Integer owner){lastOwner=owner;}public void completeOrder(int id){}
    }
    public static void main(String[] args)throws Exception{
        FakeDao db=new FakeDao();MutableClock clock=new MutableClock();SalesController s=new SalesController(db,clock);
        expect(IllegalStateException.class,s::getAllProducts,"Anonymous cannot browse");
        check(s.login("c1","ok".toCharArray()) instanceof Customer,"Runtime polymorphism: customer");
        expect(SecurityException.class,()->s.addProduct("X","Y",money("10"),1),"Customer cannot add product");
        expect(SecurityException.class,()->s.editProduct(1,"X","Y",money("10")),"Customer cannot edit product");
        expect(SecurityException.class,()->s.changeStock(1,5),"Customer cannot restock");
        expect(SecurityException.class,()->s.setProductActive(1,false),"Customer cannot archive");
        expect(SecurityException.class,()->s.completeOrder(1),"Customer cannot complete order");
        s.getAllProducts();check(!db.includedInactive,"Customers only request active products");
        expect(IllegalStateException.class,s::placeOrder,"Empty cart rejected");
        expect(IllegalArgumentException.class,()->s.addToCart(1,0),"Zero quantity rejected");
        expect(IllegalArgumentException.class,()->s.addToCart(1,-1),"Negative quantity rejected");
        s.addToCart(1,6);expect(IllegalStateException.class,()->s.addToCart(1,6),"Cumulative overselling rejected");
        check(s.getCartItems().size()==1&&s.getCartItems().getFirst().getQuantity()==6,"Cart remains unchanged after failure");
        check(s.getCartSubtotal().equals(money("153.00"))&&s.getCartDiscount()==5&&s.getCartTotal().equals(money("145.35")),"5% automatic discount");
        s.changeCartQuantity(1,8);check(s.getCartDiscount()==10&&s.getCartTotal().equals(money("183.60")),"10% automatic discount");
        expect(UnsupportedOperationException.class,()->s.getCartItems().clear(),"Cart collection is immutable");
        Product detached=s.getCartItems().getFirst().getProduct();detached.updateStock(-1);check(s.getCartItems().getFirst().getProduct().getStockQuantity()==10,"Product snapshot is protected");
        s.changeCartQuantity(1,1);check(s.getCartDiscount()==0&&s.getCartTotal().equals(money("25.50")),"No discount below threshold");
        s.removeFromCart(1);check(s.getCartItems().isEmpty(),"Remove item");s.addToCart(1,2);
        db.failCheckout=true;expect(IllegalStateException.class,s::placeOrder,"Failed checkout propagates error");check(s.getCartItems().size()==1,"Failed checkout preserves cart");
        db.failCheckout=false;check(s.placeOrder()==42&&db.lastCustomer==2&&s.getCartItems().isEmpty(),"Checkout uses session customer and clears cart only on success");
        s.getOrderHistory();check(db.lastOwner==2,"Customer history scoped to session owner");s.getOrderDetails(1);check(db.lastOwner==2,"Order details scoped to session owner");s.cancelOrder(1);check(db.lastOwner==2,"Cancellation scoped to session owner");
        s.addToCart(1,1);s.logout();expect(IllegalStateException.class,s::getCartItems,"Logout invalidates cart/session");
        s.login("c2","ok".toCharArray());check(s.getCartItems().isEmpty(),"New customer has independent cart");s.getOrderHistory();check(db.lastOwner==3,"New customer history scope");
        check(s.login("admin","ok".toCharArray()) instanceof Admin,"Runtime polymorphism: admin");s.getAllProducts();check(db.includedInactive,"Admin can see archived products");s.getOrderHistory();check(db.lastOwner==null,"Admin history includes all orders");
        expect(SecurityException.class,()->s.addToCart(1,1),"Admin cannot place customer orders");
        expect(IllegalArgumentException.class,()->s.addProduct(" ","Y",money("10"),1),"Blank product name rejected");
        expect(IllegalArgumentException.class,()->s.addProduct("X"," ",money("10"),1),"Blank category rejected");
        expect(IllegalArgumentException.class,()->s.addProduct("X","Y",money("-1"),1),"Negative price rejected");
        expect(IllegalArgumentException.class,()->s.addProduct("X","Y",money("1.001"),1),"Fractional cent rejected");
        expect(IllegalArgumentException.class,()->s.addProduct("X","Y",money("1"),-1),"Negative stock rejected");
        s.addProduct("X","Y",money("1"),1);check(db.inserts==1,"Valid product inserted only once");
        Product p=new Product(3,"Test","Test",money("0.10"),1);check(p.updateStock()&&p.getStockQuantity()==0&&!p.updateStock(),"Overloaded stock update prevents negative stock");
        check(p.updateStock(5)&&p.getStockQuantity()==5,"Positive stock adjustment");
        Order o=new Order(2);o.addItem(new OrderItem(p,3));check(o.calculateTotal().equals(money("0.30")),"Exact decimal arithmetic");
        expect(IllegalArgumentException.class,()->o.calculateTotal(120),"Discount >100% rejected");
        expect(IllegalArgumentException.class,()->o.calculateTotal(-1),"Negative discount rejected");
        for(int i=0;i<5;i++)check(s.login("c1","bad".toCharArray())==null,"Invalid password attempt "+(i+1));
        expect(IllegalStateException.class,()->s.login("c1","ok".toCharArray()),"Local login throttling after five attempts");clock.now=clock.now.plusSeconds(31);check(s.login("c1","ok".toCharArray()) instanceof Customer,"Login allowed after cooldown");
        db.failLogin=true;expect(IllegalStateException.class,()->s.login("c1","ok".toCharArray()),"Database failure distinguished from invalid password");
        db.failLogin=false;s.logout();char[] newPw="New customer!2026".toCharArray();
        expect(IllegalArgumentException.class,()->s.registerCustomer("ab","New User","new@example.test","HCMC",newPw),"Short registration username rejected");
        expect(IllegalArgumentException.class,()->s.registerCustomer("newuser"," ","new@example.test","HCMC",newPw),"Blank full name rejected");
        expect(IllegalArgumentException.class,()->s.registerCustomer("newuser","New User","bad-email","HCMC",newPw),"Invalid email rejected");
        expect(IllegalArgumentException.class,()->s.registerCustomer("newuser","New User","new@example.test"," ",newPw),"Missing address rejected");
        expect(IllegalArgumentException.class,()->s.registerCustomer("newuser","New User","new@example.test","HCMC","short".toCharArray()),"Short password rejected");
        expect(IllegalArgumentException.class,()->s.registerCustomer("admin","New User","new@example.test","HCMC",newPw),"Existing admin username protected");
        s.registerCustomer("newuser","Nguyễn An","new@example.test","HCMC",newPw);
        check(db.registered.get("newuser") instanceof Customer,"Registration creates customer only");
        expect(IllegalStateException.class,s::getAllProducts,"Registration does not create a session");
        expect(IllegalArgumentException.class,()->s.registerCustomer("newuser","Other","other@example.test","HCMC",newPw),"Duplicate username rejected");
        check(s.login("newuser","wrong".toCharArray())==null,"New account rejects incorrect password");
        Person newUser=s.login("newuser",newPw);check(newUser instanceof Customer && newUser.getFullName().equals("Nguyễn An"),"Registered customer logs in");
        expect(SecurityException.class,()->s.addProduct("X","Y",money("10"),1),"Registered customer has no admin permissions");
        expect(IllegalStateException.class,()->s.registerCustomer("another","Other","other@example.test","HCMC",newPw),"Registration blocked during session");
        s.addToCart(1,1);s.placeOrder();check(db.lastCustomer==newUser.getUserId(),"New customer can buy under own identity");
        s.getOrderHistory();check(db.lastOwner==newUser.getUserId(),"New customer history scoped to own ID");
        Arrays.fill(newPw,'\0');
        System.out.println("TOTAL PASSED: "+passed);
    }
}
