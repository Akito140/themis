package kg.ecla.themis.model;

/** The account. The password itself is not here: only its hash and the salt for the encryption key. */
public class User {
    private final int id;
    private final String username;
    private final String passwordHash;
    private final byte[] keySalt;

    public User(int id, String username, String passwordHash, byte[] keySalt) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.keySalt = keySalt;
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public byte[] getKeySalt() {
        return keySalt;
    }
}
