package kg.ecla.themis.controller;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.function.Consumer;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Window;
import javafx.util.StringConverter;
import kg.ecla.themis.Session;
import kg.ecla.themis.model.CaseStage;
import kg.ecla.themis.model.Category;
import kg.ecla.themis.model.Client;
import kg.ecla.themis.model.LegalCase;

/** The form for a new case or for changing an existing one. */
public class CaseFormController {
    static final int MAX_NUMBER = 40;
    static final int MAX_NOTES = 2000;

    @FXML private ComboBox<Client> clientBox;
    @FXML private TextField numberField;
    @FXML private DatePicker openedOnPicker;
    @FXML private ComboBox<Category> categoryBox;
    @FXML private ComboBox<CaseStage> stageBox;
    @FXML private TextArea notesArea;
    @FXML private Label clientError;
    @FXML private Label numberError;
    @FXML private Label openedOnError;
    @FXML private Label notesError;

    private Session session;
    private int caseId; // 0 for a new case
    private Consumer<LegalCase> onSaved;

    @FXML
    private void initialize() {
        categoryBox.getItems().setAll(Category.values());
        stageBox.getItems().setAll(CaseStage.values());
        openedOnPicker.setConverter(new DateText());
    }

    /** edited is null for a new case. onSaved runs after the form is closed. */
    public void open(Session session, LegalCase edited, Consumer<LegalCase> onSaved) {
        this.session = session;
        this.onSaved = onSaved;
        clientBox.getItems().setAll(session.clients().findAll());
        if (edited == null) {
            categoryBox.setValue(Category.CIVIL);
            stageBox.setValue(CaseStage.FILED);
            openedOnPicker.setValue(LocalDate.now());
        } else {
            fill(edited);
        }
    }

    private void fill(LegalCase edited) {
        caseId = edited.getId();
        for (Client client : clientBox.getItems()) {
            if (client.getId() == edited.getClientId()) {
                clientBox.setValue(client);
            }
        }
        numberField.setText(edited.getCaseNumber());
        openedOnPicker.setValue(edited.getOpenedOn());
        categoryBox.setValue(edited.getCategory());
        stageBox.setValue(edited.getStage());
        notesArea.setText(edited.getNotes());
    }

    @FXML
    private void save() {
        Client client = clientBox.getValue();
        String number = numberField.getText().strip();
        LocalDate openedOn = parseDate(openedOnPicker.getEditor().getText()); // the text the user sees
        String notes = notesArea.getText().strip();
        if (!showErrors(client, number, openedOn, notes)) {
            return;
        }
        LegalCase legalCase = new LegalCase(caseId, client.getId(), client.getFullName(), number,
            categoryBox.getValue(), stageBox.getValue(), openedOn, notes);
        session.cases().save(legalCase);
        window().hide();
        onSaved.accept(legalCase);
    }

    /** Shows a message under every wrong field. Returns true when everything is fine. */
    private boolean showErrors(Client client, String number, LocalDate openedOn, String notes) {
        String clientMessage = client == null ? "Choose a client" : null;
        String numberMessage = checkNumber(number, session.cases().isNumberTaken(number, caseId));
        String openedOnMessage = checkOpenedOn(openedOn, LocalDate.now());
        String notesMessage = checkNotes(notes);
        Dialogs.showFieldError(clientError, clientMessage);
        Dialogs.showFieldError(numberError, numberMessage);
        Dialogs.showFieldError(openedOnError, openedOnMessage);
        Dialogs.showFieldError(notesError, notesMessage);
        window().sizeToScene(); // messages need more room
        return clientMessage == null && numberMessage == null && openedOnMessage == null && notesMessage == null;
    }

    @FXML
    private void cancel() {
        window().hide();
    }

    private Window window() {
        return numberField.getScene().getWindow();
    }

    /** Each check returns the message for the user, or null when the value is fine. */
    static String checkNumber(String number, boolean taken) {
        if (number.isEmpty()) {
            return "Enter the case number";
        }
        if (number.length() > MAX_NUMBER) {
            return "The number can have up to " + MAX_NUMBER + " characters";
        }
        return taken ? "Another case already has this number" : null;
    }

    static String checkOpenedOn(LocalDate date, LocalDate today) {
        if (date == null) {
            return "Enter a real date like 2026-12-24";
        }
        return date.isAfter(today) ? "The date cannot be in the future" : null;
    }

    static String checkNotes(String notes) {
        return notes.length() > MAX_NOTES
            ? "Notes can have up to " + MAX_NOTES + " characters, now there are " + notes.length()
            : null;
    }

    /** Returns null if the text is not a real date in the form YYYY-MM-DD. */
    static LocalDate parseDate(String text) {
        try {
            return LocalDate.parse(text.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /**
     * How the DatePicker writes and reads dates. If reading threw an exception, the DatePicker would silently
     * put the old date back. With null the field becomes empty, so the user sees a message instead.
     */
    private static class DateText extends StringConverter<LocalDate> {
        @Override
        public String toString(LocalDate date) {
            return date == null ? "" : date.toString();
        }

        @Override
        public LocalDate fromString(String text) {
            return parseDate(text);
        }
    }
}
