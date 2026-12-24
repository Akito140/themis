package kg.ecla.themis.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import kg.ecla.themis.model.CaseStage;
import kg.ecla.themis.model.Category;
import kg.ecla.themis.model.Client;
import kg.ecla.themis.model.Hearing;
import kg.ecla.themis.model.LegalCase;
import kg.ecla.themis.security.Crypto;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DatabaseTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 28);
    private static Crypto crypto;

    @TempDir
    Path folder;
    private Path file;
    private Database database;
    private ClientDao clients;
    private CaseDao cases;
    private HearingDao hearings;

    @BeforeAll
    static void makeKey() throws Exception {
        crypto = new Crypto("password1".toCharArray(), new byte[16]); // slow on purpose, so once for all tests
    }

    @BeforeEach
    void open() {
        file = folder.resolve("themis.db");
        database = new Database(file);
        new UserDao(database).create("lawyer", "salt:hash", new byte[16]);
        clients = new ClientDao(database, crypto);
        cases = new CaseDao(database, crypto);
        hearings = new HearingDao(database, crypto);
    }

    private Client addClient(String name) {
        clients.save(new Client(0, name, "+996555123456"));
        return clients.findAll().stream().filter(c -> c.getFullName().equals(name)).findFirst().orElseThrow();
    }

    private LegalCase addCase(Client client, String number, CaseStage stage) {
        cases.save(new LegalCase(0, client.getId(), "", number, Category.CIVIL, stage, DAY, "Private note"));
        return cases.findAll().stream().filter(c -> c.getCaseNumber().equals(number)).findFirst().orElseThrow();
    }

    @Test
    void savesUpdatesAndDeletesCases() {
        Client client = addClient("Aibek Asanov");
        LegalCase saved = addCase(client, "C-1", CaseStage.FILED);
        assertEquals("Aibek Asanov", saved.getClientName());
        assertEquals("Private note", saved.getNotes());

        cases.save(new LegalCase(saved.getId(), client.getId(), "", "C-2", Category.FAMILY, CaseStage.DECIDED, DAY, ""));
        LegalCase updated = cases.findAll().getFirst();
        assertEquals("C-2", updated.getCaseNumber());
        assertEquals(CaseStage.DECIDED, updated.getStage());

        cases.delete(updated.getId());
        assertTrue(cases.findAll().isEmpty());
    }

    @Test
    void textWithSqlInsideIsJustText() {
        String name = "Robert'); DROP TABLE client; --";
        assertEquals(name, addClient(name).getFullName());
        assertFalse(cases.isNumberTaken("' OR '1'='1", 0));
    }

    @Test
    void sensitiveColumnsAreUnreadableInTheFile() throws Exception {
        addCase(addClient("Aibek Asanov"), "C-1", CaseStage.FILED);
        String raw = new String(Files.readAllBytes(file), StandardCharsets.ISO_8859_1);
        assertTrue(raw.contains("C-1")); // the case number is not secret
        assertFalse(raw.contains("Aibek"));
        assertFalse(raw.contains("+996"));
        assertFalse(raw.contains("Private note"));
    }

    @Test
    void foreignKeysProtectClientsAndCleanUpHearings() {
        Client client = addClient("Aibek Asanov");
        LegalCase legalCase = addCase(client, "C-1", CaseStage.IN_COURT);
        hearings.save(new Hearing(0, legalCase.getId(), "", "", DAY, LocalTime.of(10, 0), "City court", "4"));
        assertEquals(1, clients.countCases(client.getId()));
        assertThrows(DataException.class, () -> clients.delete(client.getId()));

        cases.delete(legalCase.getId());
        assertTrue(hearings.findAll().isEmpty());
        clients.delete(client.getId());
        assertTrue(clients.findAll().isEmpty());
    }

    @Test
    void hearingsAreJoinedOrderedAndNeverOverlap() {
        LegalCase legalCase = addCase(addClient("Aibek Asanov"), "C-1", CaseStage.IN_COURT);
        hearings.save(new Hearing(0, legalCase.getId(), "", "", DAY, LocalTime.of(14, 30), "City court", "4"));
        hearings.save(new Hearing(0, legalCase.getId(), "", "", DAY, LocalTime.of(9, 0), "City court", "2"));
        hearings.save(new Hearing(0, legalCase.getId(), "", "", DAY.plusDays(8), LocalTime.of(9, 0), "City court", "2"));

        List<Hearing> week = hearings.findBetween(DAY, DAY.plusDays(7));
        assertEquals(List.of(LocalTime.of(9, 0), LocalTime.of(14, 30)), week.stream().map(Hearing::getTime).toList());
        assertEquals("C-1", week.getFirst().getCaseNumber());
        assertEquals("Aibek Asanov", week.getFirst().getClientName());

        assertTrue(hearings.isTimeTaken(DAY, LocalTime.of(9, 0), 0));
        assertFalse(hearings.isTimeTaken(DAY, LocalTime.of(9, 0), week.getFirst().getId()));
        assertFalse(hearings.isTimeTaken(DAY, LocalTime.of(9, 1), 0));
    }

    @Test
    void reportsCountCases() {
        Client first = addClient("Aibek Asanov");
        Client second = addClient("Nurgul Bekova");
        addCase(first, "C-1", CaseStage.FILED);
        addCase(second, "C-2", CaseStage.FILED);
        addCase(second, "C-3", CaseStage.DECIDED);

        assertEquals(2, cases.countByStage().get(CaseStage.FILED));
        assertEquals(0, cases.countByStage().get(CaseStage.IN_COURT));
        assertEquals("Nurgul Bekova", cases.findTopClients(5).getFirst().getClientName());
        assertEquals(2, cases.findTopClients(5).getFirst().getCases());
        assertEquals(1, cases.findTopClients(1).size());
    }

    @Test
    void restoreBringsDeletedDataBack() {
        Client client = addClient("Aibek Asanov");
        Path backup = folder.resolve("копия адвоката's backup.db"); // spaces, Cyrillic and an apostrophe
        database.backupTo(backup);
        clients.delete(client.getId());
        assertTrue(clients.findAll().isEmpty());

        database.restoreFrom(backup);
        assertEquals("Aibek Asanov", clients.findAll().getFirst().getFullName());
    }

    @Test
    void wrongFileDoesNotReplaceTheData() throws Exception {
        addClient("Aibek Asanov");
        Path text = Files.writeString(folder.resolve("notes.db"), "This is not a database");
        assertThrows(DataException.class, () -> database.restoreFrom(text));
        assertThrows(DataException.class, () -> database.restoreFrom(folder.resolve("missing.db")));
        assertThrows(DataException.class, () -> database.restoreFrom(file));
        assertThrows(DataException.class, () -> database.backupTo(file));
        assertEquals(1, clients.findAll().size());
    }
}
