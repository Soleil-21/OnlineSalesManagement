package model;

public class Customer extends Person {
    private String shippingAddress;

    public Customer() {}

    public Customer(int userId, String username, String password, String fullName, String email, String shippingAddress) {
        super(userId, username, password, fullName, email);
        this.shippingAddress = shippingAddress;
    }

    @Override
    public String getRoleDescription() {
        return "Customer - Shipping to: " + shippingAddress;
    }

    public String getShippingAddress() { return shippingAddress; }
    public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }
}