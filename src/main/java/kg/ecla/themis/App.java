package kg.ecla.themis;

import java.nio.file.Path;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import kg.ecla.themis.controller.AppScreen;
import kg.ecla.themis.controller.Dialogs;
import kg.ecla.themis.controller.Views;
import kg.ecla.themis.db.DataException;
import kg.ecla.themis.db.Database;
import kg.ecla.themis.db.UserDao;
import kg.ecla.themis.security.LoginGuard;

/** Starts the app and switches between its three big screens: create account, login and main. */
public class App extends Application {
    private static final int[] ICON_SIZES = {16, 32, 48}; // Windows picks the best size for each place

    private final LoginGuard loginGuard = new LoginGuard(); // one for the whole run, so logout does not reset it
    private Stage stage;
    private Database database;
    private Session session; // null while nobody is logged in

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> Dialogs.error(stage, messageFor(error)));
        Font.loadFont(App.class.getResourceAsStream("fonts/Geologica-Light.ttf"), 16);
        Font.loadFont(App.class.getResourceAsStream("fonts/Geologica-Medium.ttf"), 16);

        for (int size : ICON_SIZES) {
            stage.getIcons().add(new Image(App.class.getResourceAsStream("icon-" + size + ".png")));
        }
        stage.setTitle("Themis");
        stage.setMinWidth(1040);
        stage.setMinHeight(700);
        stage.setScene(new Scene(new StackPane(), 1200, 780));
        stage.getScene().getStylesheets().add(Views.stylesheet());

        try {
            database = new Database(dataFile());
            showStart();
        } catch (DataException e) { // for example, the file is damaged
            Dialogs.error(null, "The data file cannot be opened: " + dataFile()
                + "\n\nIf you have a backup, put a copy of it in place of this file.");
            Platform.exit();
            return;
        }
        stage.show();
    }

    @Override
    public void stop() {
        closeSession();
    }

    /** First run: create an account. Every other time: login. */
    public void showStart() {
        closeSession();
        boolean hasAccount = new UserDao(database).find().isPresent();
        show(hasAccount ? "login" : "setup");
    }

    public void showMain(Session newSession) {
        session = newSession;
        show("main");
    }

    public Database getDatabase() {
        return database;
    }

    public Session getSession() {
        return session;
    }

    public LoginGuard getLoginGuard() {
        return loginGuard;
    }

    public Stage getStage() {
        return stage;
    }

    /** The old screen is thrown away together with the data it showed. */
    private void show(String view) {
        Views.Loaded<AppScreen> loaded = Views.load(view);
        stage.getScene().setRoot((Parent) loaded.root());
        loaded.controller().open(this);
    }

    private void closeSession() {
        if (session != null) {
            session.close();
            session = null;
        }
    }

    /** Tests and screenshots use another folder: -Dthemis.data=C:\some\folder */
    private static Path dataFile() {
        String folder = System.getProperty("themis.data");
        return folder == null ? Database.defaultFile() : Path.of(folder, "themis.db");
    }

    /** JavaFX wraps errors from button handlers, so we look for our own message inside. */
    private static String messageFor(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof DataException) {
                return cause.getMessage();
            }
        }
        return "Something went wrong. Your saved data is safe. Please try again.";
    }
}
