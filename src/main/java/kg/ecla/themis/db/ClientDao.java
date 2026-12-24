package kg.ecla.themis.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import kg.ecla.themis.model.Client;
import kg.ecla.themis.security.Crypto;

/** Clients. Name and phone are encrypted here on the way in and decrypted on the way out. */
public class ClientDao {
    private final Database database;
    private final Crypto crypto;

    public ClientDao(Database database, Crypto crypto) {
        this.database = database;
        this.crypto = crypto;
    }

    /** SQL cannot sort encrypted names, so the list is sorted in Java after decryption. */
    public List<Client> findAll() {
        String sql = "SELECT id, full_name, phone FROM client";
        List<Client> clients = new ArrayList<>();
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                clients.add(new Client(
                    rows.getInt("id"),
                    crypto.decrypt(rows.getString("full_name")),
                    crypto.decrypt(rows.getString("phone"))));
            }
        } catch (SQLException e) {
            throw new DataException("Could not load the clients", e);
        }
        clients.sort(Comparator.comparing(Client::getFullName, String.CASE_INSENSITIVE_ORDER));
        return clients;
    }

    /** Adds a new client (id 0) or updates an existing one. */
    public void save(Client client) {
        String sql = client.getId() == 0
            ? "INSERT INTO client (full_name, phone) VALUES (?, ?)"
            : "UPDATE client SET full_name = ?, phone = ? WHERE id = ?";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, crypto.encrypt(client.getFullName()));
            statement.setString(2, crypto.encrypt(client.getPhone()));
            if (client.getId() != 0) {
                statement.setInt(3, client.getId());
            }
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataException("Could not save the client", e);
        }
    }

    public int countCases(int clientId) {
        String sql = "SELECT COUNT(*) FROM legal_case WHERE client_id = ?";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, clientId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? rows.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DataException("Could not count the cases of the client", e);
        }
    }

    /** The foreign key does not let a client with cases be deleted. */
    public void delete(int id) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM client WHERE id = ?")) {
            statement.setInt(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataException("Could not delete the client", e);
        }
    }
}
