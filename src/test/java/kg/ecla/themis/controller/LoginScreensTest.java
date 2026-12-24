package kg.ecla.themis.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.concurrent.Callable;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import kg.ecla.themis.App;
import kg.ecla.themis.FxThread;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Opens the real app with an empty data folder and uses it like a person would. */
class LoginScreensTest {
    private static final String NAME = "lawyer";
    private static final String RIGHT = "correct horse";
    private static final String WRONG = "wrong password";

    @TempDir
    Path folder;
    private App app;
    private Stage stage;

    @BeforeAll
    static void startJavaFx() throws InterruptedException {
        FxThread.start();
    }

    @BeforeEach
    void openApp() throws Exception {
        System.setProperty("themis.data", folder.toString());
        FxThread.call(() -> {
            app = new App();
            stage = new Stage();
            app.start(stage);
            return null;
        });
    }

    @AfterEach
    void closeApp() throws Exception {
        FxThread.call(() -> {
            app.stop();
            stage.close();
            return null;
        });
        System.clearProperty("themis.data");
    }

    @Test
    void createAccountChecksTheFieldsAndOpensTheApp() throws Exception {
        type("usernameField", "  ");
        type("passwordField", "short");
        type("confirmField", "other");
        press("createButton");
        assertEquals("Enter a username", text("usernameError"));
        assertEquals("Use at least 8 characters", text("passwordError"));

        type("usernameField", NAME);
        type("passwordField", RIGHT);
        type("confirmField", WRONG);
        press("createButton");
        assertEquals("", text("usernameError"));
        assertEquals("", text("passwordError"));
        assertEquals("The passwords are not the same", text("confirmError"));
        assertNull(app.getSession());

        type("confirmField", RIGHT);
        press("createButton");
        waitUntil(() -> app.getSession() != null);
    }

    @Test
    void rightPasswordOpensTheAppAndWrongOneDoesNot() throws Exception {
        createAccountAndLogOut();

        logIn(NAME, WRONG);
        waitUntil(() -> text("messageLabel").equals("Invalid username or password"));
        logIn("somebody", RIGHT);
        waitUntil(() -> !button("loginButton").isDisabled());
        assertEquals("Invalid username or password", text("messageLabel"));
        assertNull(app.getSession());
        assertEquals(3, app.getLoginGuard().attemptsLeft());
        assertEquals("", field("passwordField").getText());

        logIn(NAME, RIGHT);
        waitUntil(() -> app.getSession() != null);
        assertEquals(5, app.getLoginGuard().attemptsLeft());
    }

    @Test
    void enterKeySubmitsTheForm() throws Exception {
        createAccountAndLogOut();
        type("usernameField", NAME);
        type("passwordField", RIGHT);
        FxThread.call(() -> {
            field("passwordField").requestFocus();
            field("passwordField").fireEvent(
                new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER, false, false, false, false));
            return null;
        });
        waitUntil(() -> app.getSession() != null);
    }

    @Test
    void fiveFailuresLockTheScreenAlsoAfterReturning() throws Exception {
        createAccountAndLogOut();
        for (int i = 0; i < 5; i++) {
            int expected = 4 - i;
            logIn(NAME, WRONG);
            waitUntil(() -> app.getLoginGuard().attemptsLeft() == expected);
        }
        waitUntil(() -> text("messageLabel").startsWith("Too many attempts. Try again in "));
        assertTrue(button("loginButton").isDisabled());

        FxThread.call(() -> {
            app.showStart(); // the screen is loaded again, as after logout
            return null;
        });
        assertTrue(button("loginButton").isDisabled());
        assertTrue(text("messageLabel").matches("Too many attempts\\. Try again in \\d+ seconds?\\."));

        logIn(NAME, RIGHT); // the disabled button does nothing
        assertNull(app.getSession());

        String before = text("messageLabel");
        waitUntil(() -> !text("messageLabel").equals(before)); // the countdown goes on
        assertTrue(app.getLoginGuard().isLocked());
    }

    private void createAccountAndLogOut() throws Exception {
        type("usernameField", NAME);
        type("passwordField", RIGHT);
        type("confirmField", RIGHT);
        press("createButton");
        waitUntil(() -> app.getSession() != null);
        FxThread.call(() -> {
            app.showStart();
            return null;
        });
        assertFalse(button("loginButton").isDisabled());
    }

    private void logIn(String username, String password) throws Exception {
        type("usernameField", username);
        type("passwordField", password);
        press("loginButton");
    }

    private void type(String id, String value) throws Exception {
        FxThread.call(() -> {
            field(id).setText(value);
            return null;
        });
    }

    private void press(String id) throws Exception {
        FxThread.call(() -> {
            button(id).fire();
            return null;
        });
    }

    private TextField field(String id) {
        return (TextField) find(id);
    }

    private Button button(String id) {
        return (Button) find(id);
    }

    private String text(String id) {
        return ((Label) find(id)).getText();
    }

    private Node find(String id) {
        Node node = stage.getScene().getRoot().lookup("#" + id);
        assertNotNull(node, id);
        return node;
    }

    /** The password check runs in the background, so tests ask again until the answer is there. */
    private static void waitUntil(Callable<Boolean> condition) throws Exception {
        long end = System.currentTimeMillis() + 15_000;
        while (!FxThread.call(condition)) {
            assertTrue(System.currentTimeMillis() < end, "The screen did not change in time");
            Thread.sleep(20);
        }
    }
}
