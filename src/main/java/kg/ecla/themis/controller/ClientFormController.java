package kg.ecla.themis.controller;

import java.util.function.Consumer;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Window;
import kg.ecla.themis.Session;
import kg.ecla.themis.model.Client;

/** The form for a new client or for changing an existing one. */
public class ClientFormController {
    static final int MAX_NAME = 100;

    @FXML private TextField nameField;
    @FXML private TextField phoneField;
    @FXML private Label nameError;
    @FXML private Label phoneError;

    private Session session;
    private int clientId; // 0 for a new client
    private Consumer<Client> onSaved;

    /** edited is null for a new client. onSaved runs after the form is closed. */
    public void open(Session session, Client edited, Consumer<Client> onSaved) {
        this.session = session;
        this.onSaved = onSaved;
        if (edited != null) {
            clientId = edited.getId();
            nameField.setText(edited.getFullName());
            phoneField.setText(edited.getPhone());
        }
    }

    @FXML
    private void save() {
        String name = nameField.getText().strip();
        String phone = tidyPhone(phoneField.getText());
        String nameMessage = checkName(name);
        String phoneMessage = checkPhone(phone);
        Dialogs.showFieldError(nameError, nameMessage);
        Dialogs.showFieldError(phoneError, phoneMessage);
        window().sizeToScene(); // messages need more room
        if (nameMessage != null || phoneMessage != null) {
            return;
        }
        Client client = new Client(clientId, name, phone);
        session.clients().save(client);
        window().hide();
        onSaved.accept(client);
    }

    @FXML
    private void cancel() {
        window().hide();
    }

    private Window window() {
        return nameField.getScene().getWindow();
    }

    /** Each check returns the message for the user, or null when the value is fine. */
    static String checkName(String name) {
        if (name.isEmpty()) {
            return "Enter the full name";
        }
        return name.length() > MAX_NAME ? "The name can have up to " + MAX_NAME + " characters" : null;
    }

    static String checkPhone(String phone) {
        return phone.matches("\\+\\d{10,15}") ? null : "Use the international format, for example +996 555 123 456";
    }

    /** Phones are stored without spaces, dashes and brackets: +996555123456. */
    static String tidyPhone(String phone) {
        return phone.replaceAll("[\\s()-]", "");
    }
}
