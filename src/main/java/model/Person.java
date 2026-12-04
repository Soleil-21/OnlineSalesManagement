package model;

/** Shared user identity. Passwords never belong to a session object. */
public abstract class Person {
    private final int userId;
    private final String username, fullName;
    protected final String email;
    protected Person(int userId, String username, String fullName, String email) {
        if (userId <= 0) throw new IllegalArgumentException("Invalid user ID");
        this.userId = userId;
        this.username = java.util.Objects.requireNonNull(username);
        this.fullName = java.util.Objects.requireNonNull(fullName);
        this.email = email == null ? "" : email;
    }
    public int getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getContactInfo() { return fullName + " (" + email + ")"; }
    public abstract String getRoleDescription();
}
