package kg.ecla.themis.controller;

import java.security.GeneralSecurityException;
import java.util.Arrays;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import kg.ecla.themis.App;
import kg.ecla.themis.Session;
import kg.ecla.themis.db.UserDao;
import kg.ecla.themis.security.Crypto;
import kg.ecla.themis.security.PasswordUtil;

/** First run: creates the only account of this installation and opens the main screen. */
public class SetupController implements AppScreen {
    private static final int MIN_PASSWORD = 8;

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmField;
    @FXML private Label usernameError;
    @FXML private Label passwordError;
    @FXML private Label confirmError;
    @FXML private Button createButton;

    private App app;

    @Override
    public void open(App app) {
        this.app = app;
        usernameField.requestFocus();
    }

    @FXML
    private void createAccount() {
        String username = usernameField.getText().strip();
        char[] password = passwordField.getText().toCharArray();
        if (!checkFields(username, password)) {
            Arrays.fill(password, '\0');
            return;
        }
        createButton.setDisable(true);

        // Hashing is slow on purpose, so it runs on another thread
        Task<Session> task = new Task<>() {
            @Override
            protected Session call() throws GeneralSecurityException {
                return saveAccount(username, password);
            }
        };
        task.setOnSucceeded(event -> {
            passwordField.clear();
            confirmField.clear();
            app.showMain(task.getValue());
        });
        task.setOnFailed(event -> {
            createButton.setDisable(false);
            throw new IllegalStateException("Could not create the account", task.getException()); // App shows it
        });
        Thread thread = new Thread(task, "create-account");
        thread.setDaemon(true);
        thread.start();
    }

    /** Shows a message under every wrong field. Returns true if everything is fine. */
    private boolean checkFields(String username, char[] password) {
        boolean longEnough = password.length >= MIN_PASSWORD;
        boolean same = passwordField.getText().equals(confirmField.getText());
        usernameError.setText(username.isEmpty() ? "Enter a username" : "");
        passwordError.setText(longEnough ? "" : "Use at least " + MIN_PASSWORD + " characters");
        confirmError.setText(longEnough && !same ? "The passwords are not the same" : "");
        return !username.isEmpty() && longEnough && same;
    }

    /** The password itself is not saved: only its hash and the salt for the encryption key. */
    private Session saveAccount(String username, char[] password) throws GeneralSecurityException {
        try {
            byte[] keySalt = PasswordUtil.newSalt();
            Crypto crypto = new Crypto(password, keySalt);
            new UserDao(app.getDatabase()).create(username, PasswordUtil.hash(password), keySalt);
            return new Session(app.getDatabase(), crypto);
        } finally {
            Arrays.fill(password, '\0');
        }
    }
}
