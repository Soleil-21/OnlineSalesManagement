import controller.SalesController;
import dao.DatabaseManager;
import model.*;
import java.math.BigDecimal;
import java.util.concurrent.*;
import java.util.UUID;

/** Optional integration test. Use ONLY a disposable DB seeded with 02_demo_data.sql. */
public class PostgresIntegrationTest {
    private static SalesController login(String username) {
        SalesController s = new SalesController(new DatabaseManager());
        if (s.login(username,"DemoOnly!2026".toCharArray()) == null) throw new AssertionError("Demo account unavailable: " + username);
        return s;
    }
    private static void check(boolean result,String label){if(!result)throw new AssertionError(label);System.out.println("PASS: "+label);}
    private static boolean checkout(SalesController s,CountDownLatch gate)throws InterruptedException{gate.await();try{s.placeOrder();return true;}catch(IllegalStateException e){if(!e.getMessage().startsWith("Insufficient stock"))throw e;return false;}}
    public static void main(String[] args)throws Exception {
        if(!"YES".equals(System.getenv("ALLOW_DISPOSABLE_DB_TEST"))) throw new IllegalStateException("Set ALLOW_DISPOSABLE_DB_TEST=YES only for a disposable demo database");
        SalesController admin=login("admin"),a=login("customer1"),b=login("customer2");
        String name="Integration-"+UUID.randomUUID();admin.addProduct(name,"Test",new BigDecimal("100.00"),1);
        int id=admin.searchProducts(name).getFirst().getProductId();a.addToCart(id,1);b.addToCart(id,1);
        CountDownLatch gate=new CountDownLatch(1);ExecutorService pool=Executors.newFixedThreadPool(2);
        boolean first,second;
        try{Future<Boolean> fa=pool.submit(()->checkout(a,gate)),fb=pool.submit(()->checkout(b,gate));gate.countDown();first=fa.get(45,TimeUnit.SECONDS);second=fb.get(45,TimeUnit.SECONDS);}finally{pool.shutdownNow();}
        check(first!=second,"Concurrent checkout: exactly one customer succeeds");check(admin.searchProducts(name).getFirst().getStockQuantity()==0,"Stock cannot become negative");
        SalesController winner=first?a:b,loser=first?b:a;
        Order.Summary order=winner.getOrderHistory().stream().filter(o->o.status()==Order.Status.PENDING).filter(o->winner.getOrderDetails(o.orderId()).stream().anyMatch(l->l.productId()==id)).findFirst().orElseThrow();
        check(order.totalAmount().equals(new BigDecimal("95.00")),"Database persisted automatic discount");
        check(loser.getOrderHistory().stream().noneMatch(o->o.orderId()==order.orderId()),"Database filters other customer orders");
        boolean denied=false;try{loser.getOrderDetails(order.orderId());}catch(IllegalStateException e){denied=true;}check(denied,"Other customer cannot read order details");
        denied=false;try{loser.cancelOrder(order.orderId());}catch(IllegalStateException e){denied=true;}check(denied,"Other customer cannot cancel order");
        winner.cancelOrder(order.orderId());check(admin.searchProducts(name).getFirst().getStockQuantity()==1,"Cancellation restores stock");
        denied=false;try{winner.cancelOrder(order.orderId());}catch(IllegalStateException e){denied=true;}check(denied&&admin.searchProducts(name).getFirst().getStockQuantity()==1,"Repeated cancellation cannot restore stock twice");
        admin.setProductActive(id,false);check(a.searchProducts(name).isEmpty(),"Archived product hidden from customers");
        SalesController newcomer = new SalesController(new DatabaseManager());
        String username="new-"+UUID.randomUUID();char[] pw="NewCustomer!2026".toCharArray();
        newcomer.registerCustomer(username,"New Customer","new@example.test","Demo address",pw);
        boolean duplicate=false;try{newcomer.registerCustomer(username,"Other","other@example.test","Other address",pw);}catch(IllegalArgumentException e){duplicate=true;}check(duplicate,"Duplicate username rejected by database");
        check(newcomer.login(username,pw) instanceof Customer,"Registered customer logs in through PostgreSQL");
        check(newcomer.getOrderHistory().isEmpty(),"New account starts with empty history");
        admin.setProductActive(id,true);newcomer.addToCart(id,1);int newOrder=newcomer.placeOrder();
        check(newcomer.getOrderHistory().stream().anyMatch(o->o.orderId()==newOrder),"New customer can buy and view own order");
        check(a.getOrderHistory().stream().noneMatch(o->o.orderId()==newOrder),"Other customer cannot see newly registered customer's order");
        java.util.Arrays.fill(pw,'\0');
        System.out.println("Integration test finished. Test records intentionally remain for audit; discard this demo DB when done.");
    }
}
