package kg.ecla.themis.db;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** The database file: connections, tables, backup and restore. */
public class Database {
    private static final String[] TABLES = {
        """
        CREATE TABLE IF NOT EXISTS user (
            id INTEGER PRIMARY KEY,
            username TEXT NOT NULL UNIQUE,
            password_hash TEXT NOT NULL,
            key_salt TEXT NOT NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS client (
            id INTEGER PRIMARY KEY,
            full_name TEXT NOT NULL,
            phone TEXT NOT NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS legal_case (
            id INTEGER PRIMARY KEY,
            client_id INTEGER NOT NULL REFERENCES client(id) ON DELETE RESTRICT,
            case_number TEXT NOT NULL UNIQUE,
            category TEXT NOT NULL,
            stage TEXT NOT NULL,
            opened_on TEXT NOT NULL,
            notes TEXT NOT NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS hearing (
            id INTEGER PRIMARY KEY,
            case_id INTEGER NOT NULL REFERENCES legal_case(id) ON DELETE CASCADE,
            hearing_date TEXT NOT NULL,
            hearing_time TEXT NOT NULL,
            court TEXT NOT NULL,
            room TEXT NOT NULL,
            UNIQUE (hearing_date, hearing_time)
        )"""
    };

    private final Path file;

    public Database(Path file) {
        this.file = file;
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
        } catch (IOException e) {
            throw new DataException("Could not create the data folder", e);
        }
        createTables();
    }

    /** The installed program folder is read-only, so the data lives in the user's home folder. */
    public static Path defaultFile() {
        return Path.of(System.getProperty("user.home"), ".themis", "themis.db");
    }

    /** SQLite checks foreign keys only if every new connection asks for it. */
    public Connection connect() throws SQLException {
        Connection connection = open(file);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            return connection;
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
    }

    /** Copies the whole database into a file. Encrypted columns stay encrypted in the copy. */
    public void backupTo(Path target) {
        if (isSameFile(target)) {
            throw new DataException("Choose another file: this one is the database itself");
        }
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("backup to " + quote(target));
        } catch (SQLException e) {
            throw new DataException("Could not save the backup", e);
        }
    }

    /** Replaces the current data with a backup. The file is checked first, so a wrong file changes nothing. */
    public void restoreFrom(Path source) {
        if (isSameFile(source)) {
            throw new DataException("Choose another file: this one is the database itself");
        }
        if (!isThemisBackup(source)) {
            throw new DataException("This file is not a Themis backup");
        }
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("restore from " + quote(source));
        } catch (SQLException e) {
            throw new DataException("Could not restore the backup", e);
        }
        createTables();
    }

    private void createTables() {
        try (Connection connection = connect()) {
            for (String sql : TABLES) {
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw new DataException("Could not open the database", e);
        }
    }

    /** A Themis backup is a healthy SQLite file that has our tables and an account in it. */
    private static boolean isThemisBackup(Path source) {
        if (!Files.isRegularFile(source)) {
            return false;
        }
        String tables = """
            SELECT COUNT(*) FROM sqlite_master
            WHERE type = 'table' AND name IN ('user', 'client', 'legal_case', 'hearing')""";
        try (Connection connection = open(source)) {
            return "4".equals(firstValue(connection, tables))
                && "1".equals(firstValue(connection, "SELECT COUNT(*) FROM user"))
                && "ok".equals(firstValue(connection, "PRAGMA integrity_check"));
        } catch (SQLException e) {
            return false; // not a database at all
        }
    }

    private static String firstValue(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            return rows.next() ? rows.getString(1) : "";
        }
    }

    private static Connection open(Path path) throws SQLException {
        return DriverManager.getConnection("jdbc:sqlite:" + path.toAbsolutePath());
    }

    private boolean isSameFile(Path other) {
        try {
            return Files.exists(other) && Files.isSameFile(file, other);
        } catch (IOException e) {
            throw new DataException("Could not read the chosen file", e);
        }
    }

    /** "backup to" does not accept a ? placeholder, so the path is checked and quoted by hand. */
    private static String quote(Path path) {
        String text = path.toAbsolutePath().toString();
        if (text.contains("\"")) {
            throw new DataException("The file name must not contain quotes");
        }
        return "\"" + text + "\"";
    }
}
