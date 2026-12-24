package kg.ecla.themis.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import kg.ecla.themis.model.CaseStage;
import kg.ecla.themis.model.Category;
import kg.ecla.themis.model.ClientTotal;
import kg.ecla.themis.model.LegalCase;
import kg.ecla.themis.security.Crypto;

/** Cases and the reports about them. Notes are encrypted; the client name is decrypted after the JOIN. */
public class CaseDao {
    private final Database database;
    private final Crypto crypto;

    public CaseDao(Database database, Crypto crypto) {
        this.database = database;
        this.crypto = crypto;
    }

    public List<LegalCase> findAll() {
        String sql = """
            SELECT legal_case.id, client_id, full_name, case_number, category, stage, opened_on, notes
            FROM legal_case
            JOIN client ON client.id = legal_case.client_id
            ORDER BY opened_on DESC, legal_case.id DESC""";
        List<LegalCase> cases = new ArrayList<>();
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                cases.add(new LegalCase(
                    rows.getInt("id"),
                    rows.getInt("client_id"),
                    crypto.decrypt(rows.getString("full_name")),
                    rows.getString("case_number"),
                    Category.valueOf(rows.getString("category")),
                    CaseStage.valueOf(rows.getString("stage")),
                    LocalDate.parse(rows.getString("opened_on")),
                    crypto.decrypt(rows.getString("notes"))));
            }
        } catch (SQLException e) {
            throw new DataException("Could not load the cases", e);
        }
        return cases;
    }

    /** Adds a new case (id 0) or updates an existing one. */
    public void save(LegalCase legalCase) {
        String sql = legalCase.getId() == 0
            ? """
              INSERT INTO legal_case (client_id, case_number, category, stage, opened_on, notes)
              VALUES (?, ?, ?, ?, ?, ?)"""
            : """
              UPDATE legal_case
              SET client_id = ?, case_number = ?, category = ?, stage = ?, opened_on = ?, notes = ?
              WHERE id = ?""";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, legalCase.getClientId());
            statement.setString(2, legalCase.getCaseNumber());
            statement.setString(3, legalCase.getCategory().name());
            statement.setString(4, legalCase.getStage().name());
            statement.setString(5, legalCase.getOpenedOn().toString());
            statement.setString(6, crypto.encrypt(legalCase.getNotes()));
            if (legalCase.getId() != 0) {
                statement.setInt(7, legalCase.getId());
            }
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataException("Could not save the case", e);
        }
    }

    /** True if another case already has this number. The case being edited does not count. */
    public boolean isNumberTaken(String caseNumber, int exceptId) {
        String sql = "SELECT 1 FROM legal_case WHERE case_number = ? AND id <> ?";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, caseNumber);
            statement.setInt(2, exceptId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        } catch (SQLException e) {
            throw new DataException("Could not check the case number", e);
        }
    }

    /** The hearings of the case are deleted with it (ON DELETE CASCADE). */
    public void delete(int id) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM legal_case WHERE id = ?")) {
            statement.setInt(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataException("Could not delete the case", e);
        }
    }

    /** Report: how many cases are at each stage. Stages without cases are in the map with 0. */
    public Map<CaseStage, Integer> countByStage() {
        Map<CaseStage, Integer> counts = new EnumMap<>(CaseStage.class);
        for (CaseStage stage : CaseStage.values()) {
            counts.put(stage, 0);
        }
        String sql = "SELECT stage, COUNT(*) AS total FROM legal_case GROUP BY stage";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                counts.put(CaseStage.valueOf(rows.getString("stage")), rows.getInt("total"));
            }
        } catch (SQLException e) {
            throw new DataException("Could not build the report by stage", e);
        }
        return counts;
    }

    /** Report: clients with the most cases. */
    public List<ClientTotal> findTopClients(int limit) {
        String sql = """
            SELECT full_name, COUNT(*) AS total
            FROM legal_case
            JOIN client ON client.id = legal_case.client_id
            GROUP BY client.id
            ORDER BY total DESC, client.id
            LIMIT ?""";
        List<ClientTotal> totals = new ArrayList<>();
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, limit);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    totals.add(new ClientTotal(crypto.decrypt(rows.getString("full_name")), rows.getInt("total")));
                }
            }
        } catch (SQLException e) {
            throw new DataException("Could not build the report by client", e);
        }
        return totals;
    }
}
