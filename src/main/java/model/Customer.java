package model;

public final class Customer extends Person {
    private final String shippingAddress;
    public Customer(int id, String username, String name, String email, String address) {
        super(id, username, name, email);
        this.shippingAddress = java.util.Objects.requireNonNullElse(address, "");
    }
    public String getShippingAddress() { return shippingAddress; }
    @Override public String getRoleDescription() { return "Customer - Shipping to: " + shippingAddress; }
}
