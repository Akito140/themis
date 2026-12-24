package kg.ecla.themis.controller;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.image.WritableImage;
import javafx.stage.Stage;
import javafx.stage.Window;
import javax.imageio.ImageIO;
import kg.ecla.themis.App;
import kg.ecla.themis.Session;
import kg.ecla.themis.db.UserDao;
import kg.ecla.themis.model.CaseStage;
import kg.ecla.themis.model.Category;
import kg.ecla.themis.model.Client;
import kg.ecla.themis.model.Hearing;
import kg.ecla.themis.model.LegalCase;
import kg.ecla.themis.security.Crypto;

/** Runs the real app window against a temporary database, without anybody at the mouse. */
final class FxHelper {
    private FxHelper() {
    }

    static void startToolkit() throws Exception {
        CompletableFuture<Void> ready = new CompletableFuture<>();
        try {
            Platform.startup(() -> ready.complete(null));
        } catch (IllegalStateException alreadyRunning) {
            ready.complete(null);
        }
        ready.get(20, TimeUnit.SECONDS);
        Platform.setImplicitExit(false);
    }

    /** JavaFX windows may be touched only on its own thread. Errors come back to the test. */
    static <T> T onFx(Callable<T> action) throws Exception {
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(action.call());
            } catch (Throwable error) {
                result.completeExceptionally(error);
            }
        });
        return result.get(10, TimeUnit.SECONDS);
    }

    /** Starts the app with its data in the given folder, never in the real ~/.themis. */
    static App startApp(Path folder) throws Exception {
        System.setProperty("themis.data", folder.toString());
        Thread.UncaughtExceptionHandler before = Thread.getDefaultUncaughtExceptionHandler();
        try {
            return onFx(() -> {
                App app = new App();
                Stage stage = new Stage();
                stage.setOpacity(0); // the window should not flash on the screen during tests
                app.start(stage);
                return app;
            });
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(before);
        }
    }

    static void stopApp(App app) throws Exception {
        onFx(() -> {
            app.stop();
            app.getStage().close();
            return null;
        });
    }

    /** Creates the account, so the app does not think this is the first run, and logs in. */
    static Session logIn(App app, Crypto crypto) throws Exception {
        UserDao users = new UserDao(app.getDatabase());
        if (users.find().isEmpty()) {
            users.create("lawyer", "salt:hash", new byte[16]);
        }
        Session session = new Session(app.getDatabase(), crypto);
        onFx(() -> {
            app.showMain(session);
            return null;
        });
        return session;
    }

    static LegalCase addCase(Session session, String client, String number, CaseStage stage) {
        if (session.clients().findAll().stream().noneMatch(c -> c.getFullName().equals(client))) {
            session.clients().save(new Client(0, client, "+996555123456"));
        }
        int clientId = session.clients().findAll().stream()
            .filter(c -> c.getFullName().equals(client)).findFirst().orElseThrow().getId();
        session.cases().save(new LegalCase(0, clientId, "", number, Category.CIVIL, stage, LocalDate.now(), ""));
        return session.cases().findAll().stream()
            .filter(c -> c.getCaseNumber().equals(number)).findFirst().orElseThrow();
    }

    static void addHearing(Session session, LegalCase legalCase, LocalDate date, String time, String court) {
        session.hearings().save(
            new Hearing(0, legalCase.getId(), "", "", date, LocalTime.parse(time), court, "4"));
    }

    static ButtonBase button(Parent root, String text) {
        return Stream.of(".button", ".toggle-button")
            .flatMap(type -> root.lookupAll(type).stream())
            .map(ButtonBase.class::cast)
            .filter(button -> text.equals(button.getText()))
            .findFirst().orElseThrow(() -> new AssertionError("No button " + text));
    }

    @SuppressWarnings("unchecked")
    static <T extends Node> T find(Parent root, String id) {
        return (T) root.lookup("#" + id);
    }

    /**
     * Does something that opens a window and waits for it, presses the button with this text in that window
     * and returns everything the window said.
     */
    static String answer(Runnable opensWindow, String buttonText) throws Exception {
        List<Window> before = onFx(() -> List.copyOf(Window.getWindows()));
        CompletableFuture<Void> closed = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                opensWindow.run();
                closed.complete(null);
            } catch (Throwable error) {
                closed.completeExceptionally(error);
            }
        });
        Window window = waitForNewWindow(before, closed);
        String text = onFx(() -> {
            Parent root = window.getScene().getRoot();
            String said = textOf(root);
            Platform.runLater(() -> pressOrClose(window, buttonText));
            return said;
        });
        closed.get(5, TimeUnit.SECONDS);
        return text;
    }

    private static void pressOrClose(Window window, String buttonText) {
        Parent root = window.getScene().getRoot();
        try {
            button(root, buttonText).fire();
        } catch (AssertionError error) {
            window.hide(); // otherwise the open window would block every next test
            throw error;
        }
    }

    static Window waitForNewWindow(List<Window> before, CompletableFuture<Void> closed) throws Exception {
        for (int attempt = 0; attempt < 200; attempt++) {
            if (closed.isCompletedExceptionally()) {
                closed.get(); // throws what really happened
            }
            Window found = onFx(() -> Window.getWindows().stream()
                .filter(window -> !before.contains(window)).findFirst().orElse(null));
            if (found != null) {
                return found;
            }
            Thread.sleep(25);
        }
        throw new AssertionError("No window was opened");
    }

    private static String textOf(Parent root) {
        if (root instanceof DialogPane pane) {
            assertTextIsNotCut(pane);
            return pane.getHeaderText() + "\n" + pane.getContentText();
        }
        StringBuilder text = new StringBuilder();
        root.lookupAll(".label").forEach(label -> text.append(((Label) label).getText()).append('\n'));
        return text.toString();
    }

    /** A question about lost data is useless if its end is replaced with "...". */
    private static void assertTextIsNotCut(DialogPane pane) {
        pane.applyCss();
        pane.layout();
        Label text = (Label) pane.lookup(".content.label");
        double needed = text.prefHeight(text.getWidth());
        if (text.getHeight() + 1 < needed) {
            throw new AssertionError("The text is cut, it needs " + needed + " px but has " + text.getHeight()
                + ": " + text.getText());
        }
    }

    /** Saves a picture of the window into target/shots, to look at it with own eyes. */
    static void shot(Scene scene, String name) throws Exception {
        WritableImage image = onFx(() -> {
            scene.getRoot().applyCss();
            scene.getRoot().layout();
            return scene.snapshot(null);
        });
        int width = (int) image.getWidth();
        int height = (int) image.getHeight();
        BufferedImage picture = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                picture.setRGB(x, y, image.getPixelReader().getArgb(x, y));
            }
        }
        File file = new File("target/shots/" + name + ".png");
        file.getParentFile().mkdirs();
        ImageIO.write(picture, "png", file);
    }
}
