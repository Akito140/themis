package kg.ecla.themis.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.stream.Stream;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import kg.ecla.themis.Session;
import kg.ecla.themis.model.Hearing;
import kg.ecla.themis.model.LegalCase;

/** The form for a new hearing or for changing an existing one. */
public class HearingFormController {
    private static final int COURT_LENGTH = 100;
    private static final int ROOM_LENGTH = 20;
    private static final int DATE_LENGTH = 10; // YYYY-MM-DD
    // STRICT refuses 2026-02-30 and 24:00 instead of moving them to the nearest correct value
    private static final DateTimeFormatter DATE =
        DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter TIME =
        DateTimeFormatter.ofPattern("H:mm").withResolverStyle(ResolverStyle.STRICT);

    @FXML private ComboBox<LegalCase> caseBox;
    @FXML private DatePicker datePicker;
    @FXML private TextField timeField;
    @FXML private TextField courtField;
    @FXML private TextField roomField;
    @FXML private Label caseError;
    @FXML private Label dateError;
    @FXML private Label timeError;
    @FXML private Label courtError;
    @FXML private Label roomError;

    private Session session;
    private Hearing original; // null for a new hearing

    void prepare(Session session, Hearing hearing) {
        this.session = session;
        this.original = hearing;
        datePicker.setConverter(dateConverter());
        caseBox.getItems().setAll(session.cases().findAll());
        if (hearing != null) {
            fill(hearing);
        }
    }

    private void fill(Hearing hearing) {
        for (LegalCase legalCase : caseBox.getItems()) {
            if (legalCase.getId() == hearing.getCaseId()) {
                caseBox.setValue(legalCase);
            }
        }
        datePicker.setValue(hearing.getDate());
        timeField.setText(hearing.getTime().toString());
        courtField.setText(hearing.getCourt());
        roomField.setText(hearing.getRoom());
    }

    @FXML
    private void save() {
        // The text is read, not getValue(): the value changes only when the field loses focus
        LocalDate date = parseDate(datePicker.getEditor().getText());
        LocalTime time = parseTime(timeField.getText());
        String court = courtField.getText().strip();
        String room = roomField.getText().strip();

        Dialogs.showFieldError(caseError, caseBox.getValue() == null ? "Choose a case" : null);
        Dialogs.showFieldError(dateError, date == null ? "Enter the date like 2027-01-15" : null);
        Dialogs.showFieldError(timeError, time == null ? "Enter the time like 09:30" : null);
        Dialogs.showFieldError(courtError, checkCourt(court));
        Dialogs.showFieldError(roomError, checkLength(room, ROOM_LENGTH));
        if (date != null && time != null) {
            checkMoment(date, time);
        }

        if (hasErrors()) {
            stage().sizeToScene(); // the messages need more room
            return;
        }
        int id = original == null ? 0 : original.getId();
        session.hearings().save(new Hearing(id, caseBox.getValue().getId(), "", "", date, time, court, room));
        close();
    }

    /** Rules for the date and time together: not in the past and not taken by another hearing. */
    private void checkMoment(LocalDate date, LocalTime time) {
        if (isMoved(date, time) && date.atTime(time).isBefore(LocalDateTime.now())) {
            Label place = date.isBefore(LocalDate.now()) ? dateError : timeError;
            Dialogs.showFieldError(place, "This moment has already passed. Choose a later one");
        } else if (session.hearings().isTimeTaken(date, time, original == null ? 0 : original.getId())) {
            Dialogs.showFieldError(timeError, "You already have another hearing at this date and time");
        }
    }

    /** An old hearing may stay where it is, so its court or room can still be corrected. */
    private boolean isMoved(LocalDate date, LocalTime time) {
        return original == null || !date.equals(original.getDate()) || !time.equals(original.getTime());
    }

    private boolean hasErrors() {
        return Stream.of(caseError, dateError, timeError, courtError, roomError).anyMatch(Label::isVisible);
    }

    @FXML
    private void close() {
        stage().close();
    }

    private Stage stage() {
        return (Stage) caseBox.getScene().getWindow();
    }

    /**
     * Shows dates as YYYY-MM-DD. Nonsense becomes null and empties the field, so save() asks for a date.
     * The standard converter would silently put the old date back.
     */
    private static StringConverter<LocalDate> dateConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : date.toString();
            }

            @Override
            public LocalDate fromString(String text) {
                return parseDate(text);
            }
        };
    }

    /** Returns null if the text is not a real date. */
    static LocalDate parseDate(String text) {
        String date = text.strip();
        if (date.length() != DATE_LENGTH) { // years longer than four digits would break the order in the database
            return null;
        }
        try {
            return LocalDate.parse(date, DATE);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Returns null if the text is not a time of day. "9:30" is the same as "09:30". */
    static LocalTime parseTime(String text) {
        try {
            return LocalTime.parse(text.strip(), TIME);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    static String checkCourt(String court) {
        return court.isEmpty() ? "Enter the court" : checkLength(court, COURT_LENGTH);
    }

    static String checkLength(String text, int limit) {
        return text.length() <= limit ? null : "Use up to " + limit + " characters. Now there are " + text.length();
    }
}
