package kg.ecla.themis.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import javafx.event.Event;
import javafx.scene.Parent;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import kg.ecla.themis.App;
import kg.ecla.themis.Session;
import kg.ecla.themis.model.CaseStage;
import kg.ecla.themis.model.Client;
import kg.ecla.themis.security.Crypto;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MainControllerTest {
    @TempDir
    Path folder;
    private App app;
    private Session session;
    private MainController main;

    @BeforeAll
    static void startToolkit() throws Exception {
        FxHelper.startToolkit();
    }

    @BeforeEach
    void openMainWindow() throws Exception {
        app = FxHelper.startApp(folder);
        session = FxHelper.logIn(app, new Crypto("password1".toCharArray(), new byte[16]));
        // App keeps its controller to itself, so the test loads the same screen once more
        FxHelper.onFx(() -> {
            Views.Loaded<MainController> loaded = Views.load("main");
            app.getStage().getScene().setRoot((Parent) loaded.root());
            loaded.controller().open(app);
            main = loaded.controller();
            return null;
        });
    }

    @AfterEach
    void closeWindow() throws Exception {
        FxHelper.stopApp(app);
    }

    private Parent root() {
        return app.getStage().getScene().getRoot();
    }

    private Object shownSection() {
        return ((StackPane) FxHelper.find(root(), "content")).getChildren().getFirst();
    }

    @Test
    void casesOpenFirstAndTabsSwitchSections() throws Exception {
        assertTrue(((ToggleButton) FxHelper.button(root(), "Cases")).isSelected());
        Object cases = shownSection();
        FxHelper.onFx(() -> {
            FxHelper.button(root(), "Hearings").fire();
            return null;
        });
        assertFalse(((ToggleButton) FxHelper.button(root(), "Cases")).isSelected());
        assertTrue(((ToggleButton) FxHelper.button(root(), "Hearings")).isSelected());
        assertNotNull(FxHelper.find(root(), "table"));

        Object hearings = shownSection();
        assertFalse(cases == hearings);
        FxHelper.onFx(() -> {
            FxHelper.button(root(), "Hearings").fire(); // the current tab again: stays on, loads fresh data
            return null;
        });
        assertTrue(((ToggleButton) FxHelper.button(root(), "Hearings")).isSelected());
        assertFalse(hearings == shownSection());
    }

    @Test
    void tabsWorkFromTheKeyboard() throws Exception {
        FxHelper.onFx(() -> {
            ButtonBase report = FxHelper.button(root(), "Report");
            assertTrue(report.isFocusTraversable());
            root().applyCss(); // a button reacts to keys only after the first layout
            root().layout();
            report.requestFocus();
            press(report, KeyCode.SPACE);
            return null;
        });
        assertTrue(((ToggleButton) FxHelper.button(root(), "Report")).isSelected());
        FxHelper.onFx(() -> {
            press(FxHelper.button(root(), "Clients"), KeyCode.ENTER);
            return null;
        });
        assertTrue(((ToggleButton) FxHelper.button(root(), "Clients")).isSelected());
    }

    private static void press(ButtonBase button, KeyCode key) {
        Event.fireEvent(button, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, false, false, false));
        Event.fireEvent(button, new KeyEvent(KeyEvent.KEY_RELEASED, "", "", key, false, false, false, false));
    }

    @Test
    void backupThenRestoreBringsTheDataBackAndAsksToLogIn() throws Exception {
        FxHelper.addCase(session, "Aibek Asanov", "C-1", CaseStage.FILED);
        Path backup = folder.resolve(MainController.backupName(LocalDate.of(2026, 12, 24)));
        assertEquals("themis-backup-2026-12-24.db", backup.getFileName().toString());

        String saved = FxHelper.answer(() -> main.backUpTo(backup), "OK");
        assertTrue(Files.exists(backup));
        assertTrue(saved.contains("themis-backup-2026-12-24.db"));
        assertTrue(saved.contains("only with the password"));

        session.cases().delete(session.cases().findAll().getFirst().getId());
        session.clients().save(new Client(0, "Added after the backup", "+996555000000"));

        String question = FxHelper.answer(() -> main.askAndRestore(backup), "Cancel");
        assertTrue(question.contains("will be replaced"));
        assertTrue(session.cases().findAll().isEmpty()); // Cancel changes nothing
        assertSame(session, app.getSession());

        FxHelper.answer(() -> main.askAndRestore(backup), "Replace data");
        assertNull(app.getSession()); // back at the login screen, the key is dropped
        assertThrows(IllegalStateException.class, () -> session.cases().findAll());

        Session again = FxHelper.logIn(app, new Crypto("password1".toCharArray(), new byte[16]));
        assertEquals("C-1", again.cases().findAll().getFirst().getCaseNumber());
        assertEquals(1, again.clients().findAll().size());
    }

    @Test
    void wrongFileIsRefusedAndTheUserStays() throws Exception {
        FxHelper.addCase(session, "Aibek Asanov", "C-1", CaseStage.FILED);
        Path text = Files.writeString(folder.resolve("notes.db"), "This is not a database");
        Parent before = root();

        String restoreError = FxHelper.answer(() -> main.restoreFrom(text), "OK");
        assertTrue(restoreError.contains("not a Themis backup"));
        String backupError = FxHelper.answer(() -> main.backUpTo(folder.resolve("themis.db")), "OK");
        assertTrue(backupError.contains("the database itself"));

        assertSame(before, root());
        assertSame(session, app.getSession());
        assertEquals(1, session.cases().findAll().size());
    }

    @Test
    void logOutDropsTheKeyAndTheWindow() throws Exception {
        Parent before = root();
        FxHelper.onFx(() -> {
            FxHelper.button(root(), "Log out").fire();
            return null;
        });
        assertNull(app.getSession());
        assertFalse(before == root());
        assertThrows(IllegalStateException.class, () -> session.clients().save(new Client(0, "Name", "1")));
    }
}
