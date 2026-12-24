package kg.ecla.themis.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import javafx.stage.Window;
import kg.ecla.themis.App;
import kg.ecla.themis.Session;
import kg.ecla.themis.model.CaseStage;
import kg.ecla.themis.model.Hearing;
import kg.ecla.themis.model.LegalCase;
import kg.ecla.themis.security.Crypto;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The Hearings and Report sections inside the real main window. */
class HearingsAndReportTest {
    private static final LocalDate TODAY = LocalDate.now();

    @TempDir
    Path folder;
    private App app;
    private Session session;

    @BeforeAll
    static void startToolkit() throws Exception {
        FxHelper.startToolkit();
    }

    @BeforeEach
    void openMainWindow() throws Exception {
        app = FxHelper.startApp(folder);
        session = FxHelper.logIn(app, new Crypto("password1".toCharArray(), new byte[16]));
    }

    @AfterEach
    void closeWindow() throws Exception {
        FxHelper.stopApp(app);
    }

    private Parent root() {
        return app.getStage().getScene().getRoot();
    }

    private void press(String button) throws Exception {
        FxHelper.onFx(() -> {
            FxHelper.button(root(), button).fire();
            root().applyCss(); // the content of a table or a scroll pane exists only after the first layout
            root().layout();
            return null;
        });
    }

    private TableView<Hearing> table() {
        return FxHelper.find(root(), "table");
    }

    private String datesInTable() {
        return table().getItems().stream().map(h -> h.getDate().toString()).collect(Collectors.joining(" "));
    }

    private LegalCase addThreeHearings() {
        LegalCase legalCase = FxHelper.addCase(session, "Aibek Asanov", "C-1", CaseStage.IN_COURT);
        FxHelper.addHearing(session, legalCase, TODAY.minusDays(9), "10:00", "City court");
        FxHelper.addHearing(session, legalCase, TODAY.minusDays(2), "10:00", "City court");
        FxHelper.addHearing(session, legalCase, TODAY.plusDays(3), "10:00", "City court");
        return legalCase;
    }

    @Test
    void periodsShowTheRightHearings() throws Exception {
        addThreeHearings();
        press("Hearings");
        assertEquals("" + TODAY.plusDays(3), datesInTable());
        press("Past");
        assertEquals(TODAY.minusDays(2) + " " + TODAY.minusDays(9), datesInTable()); // the latest first
        press("All");
        assertEquals(TODAY.minusDays(9) + " " + TODAY.minusDays(2) + " " + TODAY.plusDays(3), datesInTable());
    }

    @Test
    void withoutCasesTheFormDoesNotOpen() throws Exception {
        press("Hearings");
        assertEquals("No upcoming hearings", FxHelper.<Label>find(root(), "emptyText").getText());
        String message = FxHelper.answer(FxHelper.button(root(), "Add hearing")::fire, "OK");
        assertTrue(message.contains("Add a case first"));
    }

    @Test
    void deleteAsksFirst() throws Exception {
        addThreeHearings();
        press("Hearings");
        assertTrue(FxHelper.button(root(), "Delete").isDisabled()); // nothing is selected yet
        FxHelper.onFx(() -> {
            table().getSelectionModel().select(0);
            return null;
        });
        String question = FxHelper.answer(FxHelper.button(root(), "Delete")::fire, "Cancel");
        assertTrue(question.contains("case C-1"));
        assertEquals(3, session.hearings().findAll().size());

        FxHelper.answer(FxHelper.button(root(), "Delete")::fire, "Delete hearing");
        assertEquals(2, session.hearings().findAll().size());
        assertTrue(table().getItems().isEmpty());
    }

    @Test
    void newHearingAppearsInTheTable() throws Exception {
        FxHelper.addCase(session, "Aibek Asanov", "C-1", CaseStage.IN_COURT);
        press("Hearings");
        Parent form = openWindow(FxHelper.button(root(), "Add hearing")::fire);
        FxHelper.onFx(() -> {
            ComboBox<LegalCase> cases = FxHelper.find(form, "caseBox");
            cases.setValue(cases.getItems().getFirst());
            FxHelper.<DatePicker>find(form, "datePicker").setValue(TODAY.plusDays(4));
            FxHelper.<TextField>find(form, "timeField").setText("9:30");
            FxHelper.<TextField>find(form, "courtField").setText("City court");
            FxHelper.button(form, "Save hearing").fire();
            return null;
        });
        assertEquals("" + TODAY.plusDays(4), FxHelper.onFx(this::datesInTable));
    }

    @Test
    void doubleClickOpensTheHearing() throws Exception {
        addThreeHearings();
        press("Hearings");
        Parent form = openWindow(() -> {
            root().applyCss();
            root().layout();
            TableRow<?> row = (TableRow<?>) table().lookup(".table-row-cell");
            table().getSelectionModel().select(0); // in real life the first click does this
            Event.fireEvent(row, doubleClick());
        });
        assertEquals("Edit hearing", FxHelper.onFx(() -> ((Stage) form.getScene().getWindow()).getTitle()));
        assertEquals("10:00", FxHelper.<TextField>find(form, "timeField").getText());
        String shownDate = FxHelper.<DatePicker>find(form, "datePicker").getEditor().getText();
        assertEquals(TODAY.plusDays(3).toString(), shownDate); // YYYY-MM-DD
        FxHelper.onFx(() -> {
            FxHelper.button(form, "Cancel").fire();
            return null;
        });
    }

    private static MouseEvent doubleClick() {
        return new MouseEvent(MouseEvent.MOUSE_CLICKED, 5, 5, 5, 5, MouseButton.PRIMARY, 2,
            false, false, false, false, true, false, false, true, false, true, null);
    }

    /** The form waits until it is closed, so it is opened without waiting for the end of the action. */
    private static Parent openWindow(Runnable action) throws Exception {
        List<Window> before = FxHelper.onFx(() -> List.copyOf(Window.getWindows()));
        Platform.runLater(action);
        return FxHelper.waitForNewWindow(before, new CompletableFuture<>()).getScene().getRoot();
    }

    @Test
    void reportShowsOneWeekAndTheTopClients() throws Exception {
        LegalCase legalCase = addThreeHearings();
        FxHelper.addCase(session, "Nurgul Bekova", "C-2", CaseStage.FILED);
        FxHelper.addCase(session, "Nurgul Bekova", "C-3", CaseStage.FILED);
        FxHelper.addHearing(session, legalCase, TODAY.plusDays(7), "12:00", "City court");
        FxHelper.addHearing(session, legalCase, TODAY.plusDays(8), "12:00", "City court");
        press("Report");

        List<String> hearings = textsIn("hearingRows");
        assertTrue(hearings.contains(TODAY.plusDays(3).toString()));
        assertTrue(hearings.contains(TODAY.plusDays(7).toString()));
        assertFalse(hearings.contains(TODAY.plusDays(8).toString()));
        assertFalse(hearings.contains(TODAY.minusDays(2).toString()));
        assertEquals(List.of("Client", "Cases", "Nurgul Bekova", "2", "Aibek Asanov", "1"), textsIn("clientRows"));
        assertFalse(isShown("noHearings") || isShown("noCases") || isShown("noClients"));
    }

    @Test
    void emptyReportHasShortTexts() throws Exception {
        press("Report");
        assertTrue(isShown("noHearings") && isShown("noCases") && isShown("noClients"));
        assertFalse(isShown("hearingRows") || isShown("stageChart") || isShown("clientRows"));
    }

    private boolean isShown(String id) {
        return FxHelper.<Node>find(root(), id).isVisible();
    }

    private List<String> textsIn(String id) {
        return FxHelper.<Parent>find(root(), id).getChildrenUnmodifiable().stream()
            .map(label -> ((Label) label).getText()).toList();
    }
}
