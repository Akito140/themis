package kg.ecla.themis.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Base64;
import java.util.Optional;
import kg.ecla.themis.model.User;

public class UserDao {
    private final Database database;

    public UserDao(Database database) {
        this.database = database;
    }

    /** Themis has one account per installation. Empty means this is the first run. */
    public Optional<User> find() {
        String sql = "SELECT id, username, password_hash, key_salt FROM user LIMIT 1";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            if (!rows.next()) {
                return Optional.empty();
            }
            return Optional.of(new User(
                rows.getInt("id"),
                rows.getString("username"),
                rows.getString("password_hash"),
                Base64.getDecoder().decode(rows.getString("key_salt"))));
        } catch (SQLException e) {
            throw new DataException("Could not read the account", e);
        }
    }

    public void create(String username, String passwordHash, byte[] keySalt) {
        String sql = "INSERT INTO user (username, password_hash, key_salt) VALUES (?, ?, ?)";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            statement.setString(2, passwordHash);
            statement.setString(3, Base64.getEncoder().encodeToString(keySalt));
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataException("Could not create the account", e);
        }
    }
}
