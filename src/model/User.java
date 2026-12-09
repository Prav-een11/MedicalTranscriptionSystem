package model;

/**
 * Abstract base class representing a system user (Doctor or Transcriptionist).
 * Demonstrates Abstraction, Encapsulation, Constructors, and Polymorphism.
 */
public abstract class User {

    private int id;
    private String name;
    private String email;
    private String phone;

    public User() {
    }

    public User(String name, String email, String phone) {
        this.name = name;
        this.email = email;
        this.phone = phone;
    }

    public User(int id, String name, String email, String phone) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    /**
     * Returns the role name of this user (implemented polymorphically by subclasses).
     */
    public abstract String getRole();

    /**
     * Returns a formatted summary of subclass-specific details.
     */
    public abstract String displayDetails();

    /**
     * Shared concrete method available to all subclasses.
     */
    public String getContactSummary() {
        return String.format("[%s] %s | Email: %s | Phone: %s", getRole(), name, email, phone);
    }

    @Override
    public String toString() {
        return String.format("ID: %d | %s", id, getContactSummary());
    }
}
