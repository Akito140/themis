package kg.ecla.themis.controller;

import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Optional;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.util.Duration;
import kg.ecla.themis.App;
import kg.ecla.themis.Session;
import kg.ecla.themis.columns.HeroColumns;
import kg.ecla.themis.db.UserDao;
import kg.ecla.themis.model.User;
import kg.ecla.themis.security.Crypto;
import kg.ecla.themis.security.LoginGuard;
import kg.ecla.themis.security.PasswordUtil;

/** Login. Every wrong attempt takes one drum from the middle column; after the fifth one login is locked. */
public class LoginController implements AppScreen {
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Button loginButton;
    @FXML private Label messageLabel;
    @FXML private HeroColumns columns;

    private final Timeline countdown = new Timeline(new KeyFrame(Duration.millis(200), event -> showLock()));
    private App app;
    private LoginGuard guard;

    @Override
    public void open(App app) {
        this.app = app;
        guard = app.getLoginGuard(); // it lives longer than this screen, so logout does not remove the lock
        countdown.setCycleCount(Animation.INDEFINITE);
        columns.setAttemptsLeft(guard.attemptsLeft());
        if (guard.isLocked()) {
            startCountdown();
        }
        usernameField.requestFocus();
    }

    @FXML
    private void logIn() {
        String username = usernameField.getText().strip();
        char[] password = passwordField.getText().toCharArray();
        if (username.isEmpty() || password.length == 0) {
            messageLabel.setText("Enter your username and password");
            return;
        }
        passwordField.clear();
        messageLabel.setText("");
        loginButton.setDisable(true);

        // The check is slow on purpose (PBKDF2), so it runs on another thread and the window does not freeze
        Task<Optional<Session>> check = new Task<>() {
            @Override
            protected Optional<Session> call() throws GeneralSecurityException {
                return checkPassword(username, password);
            }
        };
        check.setOnSucceeded(event -> check.getValue().ifPresentOrElse(this::finish, this::refuse));
        check.setOnFailed(event -> {
            loginButton.setDisable(false);
            throw new IllegalStateException("Could not check the password", check.getException()); // App shows it
        });
        Thread thread = new Thread(check, "login");
        thread.setDaemon(true); // does not keep the app alive if the window is closed
        thread.start();
    }

    /** Returns a session with the key, or nothing if the username or the password is wrong. */
    private Optional<Session> checkPassword(String username, char[] password) throws GeneralSecurityException {
        try {
            User user = new UserDao(app.getDatabase()).find().orElseThrow();
            // The hash is checked even for a wrong username: the time must not show which of the two was wrong
            boolean passwordOk = PasswordUtil.verify(password, user.getPasswordHash());
            boolean usernameOk = user.getUsername().equals(username);
            if (!passwordOk || !usernameOk) {
                return Optional.empty();
            }
            return Optional.of(new Session(app.getDatabase(), new Crypto(password, user.getKeySalt())));
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private void finish(Session session) {
        guard.recordSuccess();
        app.showMain(session);
    }

    private void refuse() {
        guard.recordFailure();
        columns.setAttemptsLeft(guard.attemptsLeft());
        passwordField.requestFocus();
        if (guard.isLocked()) {
            startCountdown();
        } else {
            messageLabel.setText("Invalid username or password");
            loginButton.setDisable(false);
        }
    }

    private void startCountdown() {
        loginButton.setDisable(true);
        showLock();
        countdown.play();
    }

    /** Runs a few times a second while login is locked. */
    private void showLock() {
        long seconds = guard.secondsLeft();
        if (seconds > 0) {
            String unit = seconds == 1 ? " second." : " seconds.";
            messageLabel.setText("Too many attempts. Try again in " + seconds + unit);
            return;
        }
        countdown.stop();
        messageLabel.setText("");
        loginButton.setDisable(false);
        columns.setAttemptsLeft(guard.attemptsLeft());
    }
}
