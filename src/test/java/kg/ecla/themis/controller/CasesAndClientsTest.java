package kg.ecla.themis.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import kg.ecla.themis.Session;
import kg.ecla.themis.db.Database;
import kg.ecla.themis.model.CaseStage;
import kg.ecla.themis.model.Category;
import kg.ecla.themis.model.Client;
import kg.ecla.themis.model.LegalCase;
import kg.ecla.themis.security.Crypto;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Fills the real forms and tables against a temporary database. No window is shown. */
class CasesAndClientsTest {
    private static final LocalDate DAY = LocalDate.of(2026, 3, 4);
    private static Crypto crypto;

    @TempDir
    Path folder;
    private Session session;

    @BeforeAll
    static void startJavaFx() throws Exception {
        crypto = new Crypto("password1".toCharArray(), new byte[16]); // slow on purpose, so once for all tests
        try {
            Platform.startup(() -> { });
        } catch (IllegalStateException alreadyStarted) {
            // another test class of the same run has started it
        }
        Platform.setImplicitExit(false);
    }

    @BeforeEach
    void openDatabase() {
        session = new Session(new Database(folder.resolve("themis.db")), crypto);
    }

    @Test
    void clientFormExplainsMistakesAndSavesNothing() throws Exception {
        onFx(() -> {
            Node form = openClientForm(null, saved -> { });
            this.<TextField>find(form, "phoneField").setText("0555 123 456");
            press(form, "Save");
            assertTrue(find(form, "nameError").isVisible());
            assertEquals("Use the international format, for example +996 555 123 456",
                this.<Label>find(form, "phoneError").getText());
        });
        assertTrue(session.clients().findAll().isEmpty());
    }

    @Test
    void savedClientIsSelectedAndTheSearchStays() throws Exception {
        addClient("Nurgul Bekova");
        addClient("Aibek Usenov");
        onFx(() -> {
            Views.Loaded<ClientsController> clients = openSection("clients");
            TableView<Client> table = find(clients.root(), "table");
            TextField search = find(clients.root(), "searchField");
            search.setText("aibek");

            Node form = openClientForm(null, clients.controller()::showSaved);
            this.<TextField>find(form, "nameField").setText("  Aibek Asanov ");
            this.<TextField>find(form, "phoneField").setText("+996 (555) 12-34-56");
            press(form, "Save");
            assertEquals("aibek", search.getText());
            assertEquals(List.of("Aibek Asanov", "Aibek Usenov"), table.getItems().stream().map(Client::getFullName).toList());
            assertEquals("Aibek Asanov", table.getSelectionModel().getSelectedItem().getFullName());
            assertEquals("+996555123456", table.getSelectionModel().getSelectedItem().getPhone());

            form = openClientForm(table.getSelectionModel().getSelectedItem(), clients.controller()::showSaved);
            this.<TextField>find(form, "nameField").setText("Aibek Zhumabaev");
            press(form, "Save");
            assertEquals("Aibek Zhumabaev", table.getSelectionModel().getSelectedItem().getFullName());

            clients.controller().delete(table.getSelectionModel().getSelectedItem());
            assertNull(table.getSelectionModel().getSelectedItem());
        });
        assertEquals(2, session.clients().findAll().size());
    }

    @Test
    void clientTableCountsCases() throws Exception {
        Client busy = addClient("Aibek Asanov");
        Client free = addClient("Nurgul Bekova");
        addCase(busy, "C-1", CaseStage.FILED);
        addCase(busy, "C-2", CaseStage.FILED);
        onFx(() -> {
            TableView<Client> table = find(openSection("clients").root(), "table");
            TableColumn<Client, ?> cases = table.getColumns().getLast();
            assertEquals(2, cases.getCellData(busy));
            assertEquals(0, cases.getCellData(free));
        });
    }

    @Test
    void caseFormExplainsMistakesAndSavesNothing() throws Exception {
        addCase(addClient("Aibek Asanov"), "C-1", CaseStage.FILED);
        onFx(() -> {
            Node form = openCaseForm(null, saved -> { });
            this.<TextField>find(form, "numberField").setText(" C-1 ");
            DatePicker date = find(form, "openedOnPicker");
            date.getEditor().setText("nonsense");
            press(form, "Save");
            assertTrue(find(form, "clientError").isVisible());
            assertEquals("Another case already has this number", this.<Label>find(form, "numberError").getText());
            assertTrue(find(form, "openedOnError").isVisible());

            date.setValue(LocalDate.now().plusDays(1));
            press(form, "Save");
            assertEquals("The date cannot be in the future", this.<Label>find(form, "openedOnError").getText());
        });
        assertEquals(1, session.cases().findAll().size());
    }

    /** By default a DatePicker silently puts the old date back, and the user would save it without noticing. */
    @Test
    void nonsenseDoesNotBringTheOldDateBack() throws Exception {
        LegalCase saved = addCase(addClient("Aibek Asanov"), "C-1", CaseStage.FILED);
        onFx(() -> {
            Node form = openCaseForm(saved, changed -> { });
            DatePicker date = find(form, "openedOnPicker");
            assertEquals("2026-03-04", date.getEditor().getText());
            date.getEditor().setText("2026-02-30");
            date.commitValue(); // the same as leaving the field
            press(form, "Save");
            assertTrue(find(form, "openedOnError").isVisible());
        });
    }

    @Test
    void addsEditsAndDeletesACase() throws Exception {
        addClient("Aibek Asanov");
        onFx(() -> {
            Views.Loaded<CasesController> cases = openSection("cases");
            TableView<LegalCase> table = find(cases.root(), "table");
            assertFalse(find(cases.root(), "detailsPanel").isVisible());

            Node form = openCaseForm(null, cases.controller()::showSaved);
            this.<ComboBox<Client>>find(form, "clientBox").getSelectionModel().selectFirst();
            this.<TextField>find(form, "numberField").setText("C-1");
            press(form, "Save");
            assertEquals("C-1", this.<Label>find(cases.root(), "numberLabel").getText());
            assertTrue(find(cases.root(), "detailsPanel").isVisible());

            form = openCaseForm(table.getSelectionModel().getSelectedItem(), cases.controller()::showSaved);
            this.<ComboBox<CaseStage>>find(form, "stageBox").setValue(CaseStage.DECIDED);
            press(form, "Save"); // the unchanged number is not "taken"
            assertEquals("Decided", this.<Label>find(cases.root(), "stageLabel").getText());

            cases.controller().delete(table.getSelectionModel().getSelectedItem());
            assertTrue(table.getItems().isEmpty());
            assertFalse(find(cases.root(), "detailsPanel").isVisible());
        });
        assertTrue(session.cases().findAll().isEmpty());
    }

    @Test
    void searchStageFilterAndSortingWorkTogether() throws Exception {
        Client aibek = addClient("Aibek Asanov");
        addCase(aibek, "C-1", CaseStage.FILED);
        addCase(aibek, "C-3", CaseStage.FILED);
        addCase(aibek, "C-2", CaseStage.DECIDED);
        addCase(addClient("Nurgul Bekova"), "C-4", CaseStage.FILED);
        onFx(() -> {
            Views.Loaded<CasesController> cases = openSection("cases");
            TableView<LegalCase> table = find(cases.root(), "table");
            table.getSortOrder().add(table.getColumns().getFirst());
            this.<TextField>find(cases.root(), "searchField").setText("AIBEK");
            assertEquals(List.of("C-1", "C-2", "C-3"), numbers(table));

            this.<ComboBox<String>>find(cases.root(), "stageFilter").setValue("Filed");
            assertEquals(List.of("C-1", "C-3"), numbers(table));

            table.getSelectionModel().select(1);
            cases.controller().open(session); // the user comes back to the section
            assertEquals(List.of("C-1", "C-3"), numbers(table));
            assertEquals("C-3", table.getSelectionModel().getSelectedItem().getCaseNumber());
        });
    }

    private Client addClient(String name) {
        session.clients().save(new Client(0, name, "+996555123456"));
        return session.clients().findAll().stream().filter(c -> c.getFullName().equals(name)).findFirst().orElseThrow();
    }

    private LegalCase addCase(Client client, String number, CaseStage stage) {
        session.cases().save(new LegalCase(0, client.getId(), "", number, Category.CIVIL, stage, DAY, ""));
        return session.cases().findAll().stream().filter(c -> c.getCaseNumber().equals(number)).findFirst().orElseThrow();
    }

    private static List<String> numbers(TableView<LegalCase> table) {
        return table.getItems().stream().map(LegalCase::getCaseNumber).toList();
    }

    private <C extends DataScreen> Views.Loaded<C> openSection(String name) {
        Views.Loaded<C> section = Views.load(name);
        putInWindow(section.root());
        section.controller().open(session);
        return section;
    }

    private Node openClientForm(Client edited, Consumer<Client> onSaved) {
        Views.Loaded<ClientFormController> form = Views.load("client-form");
        form.controller().open(session, edited, onSaved);
        putInWindow(form.root());
        return form.root();
    }

    private Node openCaseForm(LegalCase edited, Consumer<LegalCase> onSaved) {
        Views.Loaded<CaseFormController> form = Views.load("case-form");
        form.controller().open(session, edited, onSaved);
        putInWindow(form.root());
        return form.root();
    }

    /** The window stays hidden, but controls get their real look and behaviour. */
    private static void putInWindow(Node root) {
        Scene scene = new Scene((Parent) root);
        new Stage().setScene(scene);
        scene.snapshot(null); // draws the controls once, for example the text of the DatePicker
    }

    @SuppressWarnings("unchecked")
    private <N extends Node> N find(Node root, String id) {
        return (N) root.lookup("#" + id);
    }

    private static void press(Node root, String text) {
        root.lookupAll(".button").stream()
            .map(Button.class::cast)
            .filter(button -> button.getText().equals(text))
            .findFirst().orElseThrow().fire();
    }

    /** Controls may be used only on the JavaFX thread. A failed check there must fail the test here. */
    private static void onFx(Runnable steps) throws Exception {
        CompletableFuture<Void> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                steps.run();
                result.complete(null);
            } catch (Throwable error) {
                result.completeExceptionally(error);
            }
        });
        result.get(30, TimeUnit.SECONDS);
    }
}
