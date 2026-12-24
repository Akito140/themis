package kg.ecla.themis.controller;

import java.util.Optional;
import java.util.function.Consumer;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

/** Small windows on top of the main one: forms, questions and messages. */
public final class Dialogs {
    private Dialogs() {
    }

    /** Asks before something that cannot be undone. The action names what happens: "Delete case". */
    public static boolean confirm(Window owner, String question, String details, String action) {
        ButtonType yes = new ButtonType(action, ButtonBar.ButtonData.OK_DONE);
        ButtonType no = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, details, yes, no);
        return showAlert(alert, owner, question).orElse(no) == yes;
    }

    public static void info(Window owner, String title, String details) {
        showAlert(new Alert(Alert.AlertType.INFORMATION, details), owner, title);
    }

    public static void error(Window owner, String message) {
        showAlert(new Alert(Alert.AlertType.ERROR, message), owner, "That did not work");
    }

    /** Opens a form from an FXML file and waits until it is closed. prepare fills the controller first. */
    public static <C> void openForm(Window owner, String view, String title, Consumer<C> prepare) {
        Views.Loaded<C> loaded = Views.load(view);
        prepare.accept(loaded.controller());
        Stage stage = new Stage();
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle(title);
        stage.setResizable(false);
        stage.setScene(new Scene((Parent) loaded.root()));
        stage.getScene().getStylesheets().add(Views.stylesheet());
        stage.showAndWait();
    }

    /** Shows a message under a form field, or hides the label when the message is null. */
    public static void showFieldError(Label label, String message) {
        label.setText(message == null ? "" : message);
        label.setVisible(message != null);
        label.setManaged(message != null);
    }

    private static Optional<ButtonType> showAlert(Alert alert, Window owner, String header) {
        if (owner != null && owner.isShowing()) {
            alert.initOwner(owner);
        }
        alert.setTitle("Themis");
        alert.setHeaderText(header);
        alert.setGraphic(null);
        alert.getDialogPane().getStylesheets().add(Views.stylesheet());
        alert.getDialogPane().setPrefWidth(480);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE); // otherwise JavaFX cuts a long text with "..."
        return alert.showAndWait();
    }
}
