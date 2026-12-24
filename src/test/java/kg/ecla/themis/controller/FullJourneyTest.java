package kg.ecla.themis.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Window;
import kg.ecla.themis.App;
import kg.ecla.themis.Session;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The whole way of a user through the real screens: first run, data, backup, logout, login, delete, restore. */
class FullJourneyTest {
    private static final String PASSWORD = "journey-pass";

    @TempDir
    Path folder;
    private App app;

    @BeforeAll
    static void startToolkit() throws Exception {
        FxHelper.startToolkit();
    }

    @Test
    void fromFirstRunToRestoredBackup() throws Exception {
        app = FxHelper.startApp(folder);
        createAccount();
        addData();
        assertEverythingIsShown();
        assertNothingSecretInTheFile();

        Path backup = folder.resolve("backup.db");
        app.getDatabase().backupTo(backup);

        Session old = app.getSession();
        press("Log out");
        assertNull(app.getSession());
        assertThrows(IllegalStateException.class, () -> old.clients().findAll());

        logIn("wrong-password");
        waitFor(() -> text("messageLabel").equals("Invalid username or password"));
        assertNull(app.getSession());
        logIn(PASSWORD);
        waitFor(() -> app.getSession() != null);

        deleteTheCase();
        assertTrue(app.getSession().hearings().findAll().isEmpty()); // went away with the case

        FxHelper.onFx(() -> {
            app.getDatabase().restoreFrom(backup);
            app.showStart();
            return null;
        });
        logIn(PASSWORD);
        waitFor(() -> app.getSession() != null);
        assertEverythingIsShown();
        FxHelper.stopApp(app);
    }

    private void createAccount() throws Exception {
        FxHelper.onFx(() -> {
            type(root(), "usernameField", "lawyer");
            type(root(), "passwordField", PASSWORD);
            type(root(), "confirmField", PASSWORD);
            return null;
        });
        press("Create account");
        waitFor(() -> app.getSession() != null);
    }

    private void addData() throws Exception {
        press("Clients");
        submitForm("Add client", "Save", form -> {
            type(form, "nameField", "Aibek Asanov");
            type(form, "phoneField", "+996 555 123 456");
        });
        press("Cases");
        submitForm("Add case", "Save", form -> {
            FxHelper.<ComboBox<?>>find(form, "clientBox").getSelectionModel().select(0);
            type(form, "numberField", "C-2026-014");
            FxHelper.<TextArea>find(form, "notesArea").setText("The witness is abroad");
        });
        press("Hearings");
        submitForm("Add hearing", "Save hearing", form -> {
            FxHelper.<ComboBox<?>>find(form, "caseBox").getSelectionModel().select(0);
            FxHelper.<DatePicker>find(form, "datePicker").setValue(LocalDate.now().plusDays(2));
            type(form, "timeField", "10:30");
            type(form, "courtField", "City court");
        });
    }

    private void assertEverythingIsShown() throws Exception {
        press("Cases");
        assertEquals(1, rows());
        press("Clients");
        assertEquals(1, rows());
        press("Hearings");
        assertEquals(1, rows());
        press("Report");
        Session session = app.getSession();
        assertEquals("Aibek Asanov", session.cases().findAll().getFirst().getClientName());
        assertEquals("The witness is abroad", session.cases().findAll().getFirst().getNotes());
    }

    private void assertNothingSecretInTheFile() throws Exception {
        String raw = new String(Files.readAllBytes(folder.resolve("themis.db")), StandardCharsets.ISO_8859_1);
        assertTrue(raw.contains("C-2026-014"));
        for (String secret : List.of("Aibek", "996555", "witness", PASSWORD)) {
            assertFalse(raw.contains(secret), secret + " is readable in the file");
        }
    }

    private void deleteTheCase() throws Exception {
        press("Cases");
        FxHelper.onFx(() -> {
            table().getSelectionModel().select(0);
            return null;
        });
        String question = FxHelper.answer(() -> FxHelper.button(root(), "Delete").fire(), "Delete case");
        assertTrue(question.contains("Its 1 hearing will be deleted too"));
        assertEquals(0, rows());
    }

    private void logIn(String password) throws Exception {
        FxHelper.onFx(() -> {
            type(root(), "usernameField", "lawyer");
            type(root(), "passwordField", password);
            return null;
        });
        press("Log in");
    }

    /** Opens a form with one button, fills it and saves it. The form closes only if every check passed. */
    private void submitForm(String openButton, String saveButton, Consumer<Parent> fill) throws Exception {
        List<Window> before = FxHelper.onFx(() -> List.copyOf(Window.getWindows()));
        Platform.runLater(() -> FxHelper.button(root(), openButton).fire());
        Window form = FxHelper.waitForNewWindow(before, new CompletableFuture<>());
        FxHelper.onFx(() -> {
            Parent formRoot = form.getScene().getRoot();
            formRoot.applyCss();
            formRoot.layout();
            fill.accept(formRoot);
            FxHelper.button(formRoot, saveButton).fire();
            return null;
        });
        waitFor(() -> !form.isShowing());
    }

    private void press(String button) throws Exception {
        FxHelper.onFx(() -> {
            FxHelper.button(root(), button).fire();
            return null;
        });
    }

    /** Password checks run on another thread, so the test waits for the result, 10 seconds at most. */
    private static void waitFor(Callable<Boolean> condition) throws Exception {
        for (int attempt = 0; attempt < 400; attempt++) {
            if (FxHelper.onFx(condition)) {
                return;
            }
            Thread.sleep(25);
        }
        throw new AssertionError("Nothing happened in 10 seconds");
    }

    private static void type(Parent parent, String field, String text) {
        FxHelper.<TextField>find(parent, field).setText(text);
    }

    private String text(String label) {
        return FxHelper.<Label>find(root(), label).getText();
    }

    private int rows() throws Exception {
        return FxHelper.onFx(() -> table().getItems().size());
    }

    private TableView<?> table() {
        return FxHelper.find(root(), "table");
    }

    private Parent root() {
        return app.getStage().getScene().getRoot();
    }
}
