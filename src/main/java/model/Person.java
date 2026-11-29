package model;

public abstract class Person {
    private int userId;
    public String fullName; // Public theo yêu cầu giải thích Access Control trong Report
    protected String email;
    private String username;
    private String password;

    public Person() {}

    public Person(int userId, String username, String password, String fullName, String email) {
        this.userId = userId;
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.email = email;
    }

    // Abstract method bắt buộc các lớp con phải Override
    public abstract String getRoleDescription();

    // Concrete method
    public String getContactInfo() {
        return fullName + " (" + email + ")";
    }

    // Getters & Setters (Encapsulation)
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}