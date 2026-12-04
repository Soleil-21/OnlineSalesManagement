package model;

public final class Admin extends Person {
    private final String department;
    public Admin(int id, String username, String name, String email, String department) {
        super(id, username, name, email);
        this.department = java.util.Objects.requireNonNullElse(department, "Sales");
    }
    public String getDepartment() { return department; }
    @Override public String getRoleDescription() { return "Administrator - Department: " + department; }
}
