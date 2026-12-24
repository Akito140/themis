package kg.ecla.themis.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import kg.ecla.themis.model.Hearing;
import kg.ecla.themis.security.Crypto;

/** Court hearings, always read together with the case number and the client name. */
public class HearingDao {
    private final Database database;
    private final Crypto crypto;

    public HearingDao(Database database, Crypto crypto) {
        this.database = database;
        this.crypto = crypto;
    }

    /** Hearings from one day to another, both days included, in time order. */
    public List<Hearing> findBetween(LocalDate from, LocalDate to) {
        String sql = """
            SELECT hearing.id, case_id, case_number, full_name, hearing_date, hearing_time, court, room
            FROM hearing
            JOIN legal_case ON legal_case.id = hearing.case_id
            JOIN client ON client.id = legal_case.client_id
            WHERE hearing_date BETWEEN ? AND ?
            ORDER BY hearing_date, hearing_time""";
        List<Hearing> hearings = new ArrayList<>();
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, from.toString());
            statement.setString(2, to.toString());
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    hearings.add(new Hearing(
                        rows.getInt("id"),
                        rows.getInt("case_id"),
                        rows.getString("case_number"),
                        crypto.decrypt(rows.getString("full_name")),
                        LocalDate.parse(rows.getString("hearing_date")),
                        LocalTime.parse(rows.getString("hearing_time")),
                        rows.getString("court"),
                        rows.getString("room")));
                }
            }
        } catch (SQLException e) {
            throw new DataException("Could not load the hearings", e);
        }
        return hearings;
    }

    /** Dates are stored as YYYY-MM-DD text, so they compare correctly as text up to the year 9999. */
    public List<Hearing> findAll() {
        return findBetween(LocalDate.of(1, 1, 1), LocalDate.of(9999, 12, 31));
    }

    /** Adds a new hearing (id 0) or updates an existing one. */
    public void save(Hearing hearing) {
        String sql = hearing.getId() == 0
            ? "INSERT INTO hearing (case_id, hearing_date, hearing_time, court, room) VALUES (?, ?, ?, ?, ?)"
            : """
              UPDATE hearing SET case_id = ?, hearing_date = ?, hearing_time = ?, court = ?, room = ?
              WHERE id = ?""";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, hearing.getCaseId());
            statement.setString(2, hearing.getDate().toString());
            statement.setString(3, hearing.getTime().toString());
            statement.setString(4, hearing.getCourt());
            statement.setString(5, hearing.getRoom());
            if (hearing.getId() != 0) {
                statement.setInt(6, hearing.getId());
            }
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataException("Could not save the hearing", e);
        }
    }

    /** True if another hearing is already planned for this moment: the lawyer cannot be in two courts. */
    public boolean isTimeTaken(LocalDate date, LocalTime time, int exceptId) {
        String sql = "SELECT 1 FROM hearing WHERE hearing_date = ? AND hearing_time = ? AND id <> ?";
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, date.toString());
            statement.setString(2, time.toString());
            statement.setInt(3, exceptId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        } catch (SQLException e) {
            throw new DataException("Could not check the time of the hearing", e);
        }
    }

    public void delete(int id) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM hearing WHERE id = ?")) {
            statement.setInt(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataException("Could not delete the hearing", e);
        }
    }
}
