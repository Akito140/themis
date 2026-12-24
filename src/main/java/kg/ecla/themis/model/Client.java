package kg.ecla.themis.model;

public class Client {
    private final int id; // 0 for a client that is not saved yet
    private final String fullName;
    private final String phone;

    public Client(int id, String fullName, String phone) {
        this.id = id;
        this.fullName = fullName;
        this.phone = phone;
    }

    public int getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    @Override
    public String toString() {
        return fullName; // shown in the client list of the case form
    }
}
