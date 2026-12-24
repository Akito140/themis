package kg.ecla.themis.controller;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Window;
import kg.ecla.themis.App;
import kg.ecla.themis.Session;
import kg.ecla.themis.model.CaseStage;
import kg.ecla.themis.model.LegalCase;
import kg.ecla.themis.security.Crypto;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Not a check but a camera: mvnw test -Dtest=MainShots puts pictures of the screens into target/shots. */
class MainShots {
    private static final LocalDate TODAY = LocalDate.now();

    @TempDir
    Path folder;

    @BeforeAll
    static void startToolkit() throws Exception {
        FxHelper.startToolkit();
    }

    @Test
    void takePictures() throws Exception {
        App app = FxHelper.startApp(folder);
        Session session = FxHelper.logIn(app, new Crypto("password1".toCharArray(), new byte[16]));
        shotSection(app, "Hearings", "hearings-empty", 1200, 780);
        shotSection(app, "Report", "report-empty", 1200, 780);

        fill(session);
        shotSection(app, "Cases", "main", 1200, 780);
        shotSection(app, "Report", "report", 1200, 780);
        shotSection(app, "Report", "report-small", 1040, 700);
        shotSection(app, "Hearings", "hearings", 1200, 780);
        FxHelper.onFx(() -> {
            Parent root = app.getStage().getScene().getRoot();
            FxHelper.<TableView<?>>find(root, "table").getSelectionModel().select(1);
            return null;
        });
        FxHelper.shot(app.getStage().getScene(), "hearings-selected");
        shotSection(app, "Hearings", "hearings-small", 1040, 700);
        shotForm(app);
        FxHelper.stopApp(app);
    }

    private static void shotSection(App app, String tab, String name, int width, int height) throws Exception {
        FxHelper.onFx(() -> {
            app.getStage().setWidth(width);
            app.getStage().setHeight(height);
            FxHelper.button(app.getStage().getScene().getRoot(), tab).fire();
            return null;
        });
        Thread.sleep(tab.equals("Report") ? 3400 : 300); // the columns of the chart need time to build
        FxHelper.shot(app.getStage().getScene(), name);
    }

    private static void shotForm(App app) throws Exception {
        List<Window> before = FxHelper.onFx(() -> List.copyOf(Window.getWindows()));
        Parent root = app.getStage().getScene().getRoot();
        Platform.runLater(() -> FxHelper.button(root, "Add hearing").fire());
        Scene form = FxHelper.waitForNewWindow(before, new CompletableFuture<>()).getScene();
        FxHelper.shot(form, "form");
        FxHelper.onFx(() -> {
            FxHelper.<DatePicker>find(form.getRoot(), "datePicker").getEditor().setText("next Friday");
            FxHelper.<TextField>find(form.getRoot(), "roomField").setText("Second floor, the room on the left");
            FxHelper.button(form.getRoot(), "Save hearing").fire();
            return null;
        });
        Thread.sleep(300);
        FxHelper.shot(form, "form-errors");
        FxHelper.onFx(() -> {
            FxHelper.button(form.getRoot(), "Cancel").fire();
            return null;
        });
    }

    private static void fill(Session session) {
        LegalCase first = FxHelper.addCase(session, "Aibek Asanov", "C-2026-014", CaseStage.IN_COURT);
        LegalCase second = FxHelper.addCase(session, "Nurgul Bekova", "F-2026-003", CaseStage.PREPARATION);
        LegalCase third = FxHelper.addCase(session, "Nurgul Bekova", "L-2026-021", CaseStage.IN_COURT);
        FxHelper.addCase(session, "Osoo Ala-Too Construction and Development", "A-2026-117", CaseStage.FILED);
        FxHelper.addCase(session, "Daniyar Toktosunov", "K-2025-009", CaseStage.DECIDED);
        FxHelper.addCase(session, "Elena Petrova", "C-2026-030", CaseStage.FILED);
        FxHelper.addCase(session, "Meerim Sydykova", "C-2026-031", CaseStage.FILED);
        FxHelper.addHearing(session, first, TODAY.minusDays(20), "10:00", "Pervomaisky district court");
        FxHelper.addHearing(session, first, TODAY.plusDays(1), "09:30", "Pervomaisky district court");
        FxHelper.addHearing(session, second, TODAY.plusDays(1), "14:00", "Leninsky district court");
        FxHelper.addHearing(session, third, TODAY.plusDays(5), "11:15",
            "Administrative court of the city of Bishkek, second building");
        FxHelper.addHearing(session, second, TODAY.plusDays(30), "10:00", "Leninsky district court");
    }
}
