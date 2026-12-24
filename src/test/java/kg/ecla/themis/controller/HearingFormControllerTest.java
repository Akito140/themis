package kg.ecla.themis.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import kg.ecla.themis.Session;
import kg.ecla.themis.db.Database;
import kg.ecla.themis.model.CaseStage;
import kg.ecla.themis.model.Hearing;
import kg.ecla.themis.model.LegalCase;
import kg.ecla.themis.security.Crypto;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Fills the real form, presses the real button and looks at the messages and at the database. */
class HearingFormControllerTest {
    private static final LocalDate TOMORROW = LocalDate.now().plusDays(1);
    private static final LocalDate LAST_WEEK = LocalDate.now().minusDays(7);
    private static Crypto crypto;

    @TempDir
    Path folder;
    private Session session;
    private LegalCase legalCase;
    private Parent form;

    @BeforeAll
    static void startToolkit() throws Exception {
        FxHelper.startToolkit();
        crypto = new Crypto("password1".toCharArray(), new byte[16]);
    }

    @BeforeEach
    void addOneCase() {
        session = new Session(new Database(folder.resolve("themis.db")), crypto);
        legalCase = FxHelper.addCase(session, "Aibek Asanov", "C-1", CaseStage.IN_COURT);
    }

    /** hearing is null for a new one. The window is not shown. */
    private void openForm(Hearing hearing) throws Exception {
        form = FxHelper.onFx(() -> {
            Views.Loaded<HearingFormController> loaded = Views.load("hearing-form");
            loaded.controller().prepare(session, hearing);
            new Stage().setScene(new Scene((Parent) loaded.root()));
            return (Parent) loaded.root();
        });
    }

    private void fillAndSave(String date, String time, String court, String room) throws Exception {
        FxHelper.onFx(() -> {
            ComboBox<LegalCase> cases = FxHelper.find(form, "caseBox");
            cases.setValue(cases.getItems().getFirst());
            FxHelper.<DatePicker>find(form, "datePicker").getEditor().setText(date);
            FxHelper.<TextField>find(form, "timeField").setText(time);
            FxHelper.<TextField>find(form, "courtField").setText(court);
            FxHelper.<TextField>find(form, "roomField").setText(room);
            FxHelper.button(form, "Save hearing").fire();
            return null;
        });
    }

    /** The message under a field, or null if there is none. */
    private String error(String id) {
        Label label = FxHelper.find(form, id);
        return label.isVisible() ? label.getText() : null;
    }

    private Hearing addHearing(LocalDate date, String time) {
        FxHelper.addHearing(session, legalCase, date, time, "City court");
        return session.hearings().findBetween(date, date).getFirst();
    }

    @Test
    void readsOnlyRealDatesAndTimes() {
        assertEquals(LocalDate.of(2028, 2, 29), HearingFormController.parseDate(" 2028-02-29 "));
        for (String wrong : List.of("", "tomorrow", "28.12.2026", "2026-02-30", "2026-13-01", "+12026-12-28")) {
            assertNull(HearingFormController.parseDate(wrong), wrong);
        }
        assertEquals(LocalTime.of(9, 30), HearingFormController.parseTime("9:30"));
        assertEquals(LocalTime.of(0, 0), HearingFormController.parseTime("00:00"));
        for (String wrong : List.of("", "noon", "24:00", "12:60", "9.30", "10:00:30", "9:30 PM")) {
            assertNull(HearingFormController.parseTime(wrong), wrong);
        }
    }

    @Test
    void savesACorrectHearing() throws Exception {
        openForm(null);
        fillAndSave(TOMORROW.toString(), "14:30", "  City court  ", "");
        Hearing saved = session.hearings().findAll().getFirst();
        assertEquals("C-1", saved.getCaseNumber());
        assertEquals(TOMORROW, saved.getDate());
        assertEquals(LocalTime.of(14, 30), saved.getTime());
        assertEquals("City court", saved.getCourt());
        assertEquals("", saved.getRoom());
    }

    @Test
    void emptyFormExplainsWhatIsMissing() throws Exception {
        openForm(null);
        FxHelper.onFx(() -> {
            FxHelper.button(form, "Save hearing").fire();
            return null;
        });
        assertNotNull(error("caseError"));
        assertNotNull(error("dateError"));
        assertNotNull(error("timeError"));
        assertNotNull(error("courtError"));
        assertNull(error("roomError")); // the room is not required
        assertTrue(session.hearings().findAll().isEmpty());
    }

    @Test
    void longTextIsRefused() throws Exception {
        openForm(null);
        fillAndSave(TOMORROW.toString(), "10:00", "c".repeat(101), "r".repeat(21));
        assertNotNull(error("courtError"));
        assertNotNull(error("roomError"));
        assertTrue(session.hearings().findAll().isEmpty());

        fillAndSave(TOMORROW.toString(), "10:00", "c".repeat(100), "r".repeat(20));
        assertEquals(1, session.hearings().findAll().size());
    }

    @Test
    void newHearingCannotBeInThePast() throws Exception {
        openForm(null);
        fillAndSave(LAST_WEEK.toString(), "10:00", "City court", "");
        assertNotNull(error("dateError"));
        assertTrue(session.hearings().findAll().isEmpty());
    }

    @Test
    void pastHearingKeepsItsMomentButCannotMoveInsideThePast() throws Exception {
        Hearing past = addHearing(LAST_WEEK, "10:00");
        openForm(past);
        fillAndSave(LAST_WEEK.plusDays(1).toString(), "10:00", "City court", "12");
        assertNotNull(error("dateError"));

        fillAndSave(LAST_WEEK.toString(), "10:00", "Supreme court", "12");
        Hearing saved = session.hearings().findAll().getFirst();
        assertEquals("Supreme court", saved.getCourt());
        assertEquals(past.getId(), saved.getId());
    }

    @Test
    void twoHearingsAtTheSameTimeAreRefused() throws Exception {
        Hearing first = addHearing(TOMORROW, "10:00");
        openForm(null);
        fillAndSave(TOMORROW.toString(), "10:00", "Another court", "");
        assertTrue(error("timeError").contains("already have another hearing"));
        assertEquals(1, session.hearings().findAll().size());

        openForm(first); // the edited hearing does not clash with itself
        fillAndSave(TOMORROW.toString(), "10:00", "Another court", "");
        assertEquals("Another court", session.hearings().findAll().getFirst().getCourt());
    }

    @Test
    void nonsenseInTheDateFieldGivesAMessageAndSavesNothing() throws Exception {
        openForm(addHearing(TOMORROW, "10:00"));
        fillAndSave("next Friday", "10:00", "Another court", "");
        assertNotNull(error("dateError"));
        assertEquals("City court", session.hearings().findAll().getFirst().getCourt());
    }

    @Test
    void nonsenseThatLostFocusDoesNotBringTheOldDateBack() throws Exception {
        openForm(addHearing(TOMORROW, "10:00"));
        FxHelper.onFx(() -> {
            DatePicker picker = FxHelper.find(form, "datePicker");
            picker.getEditor().setText("next Friday");
            picker.commitValue(); // the same as leaving the field with Tab
            FxHelper.button(form, "Save hearing").fire();
            return null;
        });
        assertNotNull(error("dateError"));
    }
}
