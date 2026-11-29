package model;

public class Admin extends Person {
    private String department;

    public Admin() {}

    public Admin(int userId, String username, String password, String fullName, String email, String department) {
        super(userId, username, password, fullName, email);
        this.department = department;
    }

    @Override
    public String getRoleDescription() {
        return "Administrator - Department: " + department;
    }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
}