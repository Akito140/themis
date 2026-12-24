package kg.ecla.themis.controller;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.TableView;
import javafx.stage.Window;
import kg.ecla.themis.App;
import kg.ecla.themis.Session;
import kg.ecla.themis.model.CaseStage;
import kg.ecla.themis.model.Category;
import kg.ecla.themis.model.Client;
import kg.ecla.themis.model.Hearing;
import kg.ecla.themis.model.LegalCase;
import kg.ecla.themis.security.Crypto;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A camera for the documents: mvnw test -Dtest=DocShots puts the pictures into target/shots. All names are invented. */
class DocShots {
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
        resize(app);
        Thread.sleep(3400); // the columns need time to build
        FxHelper.shot(app.getStage().getScene(), "setup");

        Session session = FxHelper.logIn(app, new Crypto("password1".toCharArray(), new byte[16]));
        fill(session);
        section(app, "Cases", 3);
        section(app, "Clients", 0);
        section(app, "Hearings", 0);
        section(app, "Report", -1);
        restoreQuestion(app);

        FxHelper.onFx(() -> {
            app.showStart();
            return null;
        });
        Thread.sleep(3400);
        FxHelper.shot(app.getStage().getScene(), "login");
        FxHelper.stopApp(app);
    }

    private static void resize(App app) throws Exception {
        FxHelper.onFx(() -> {
            app.getStage().setWidth(1200);
            app.getStage().setHeight(780);
            return null;
        });
    }

    private static void section(App app, String tab, int selectedRow) throws Exception {
        FxHelper.onFx(() -> {
            FxHelper.button(app.getStage().getScene().getRoot(), tab).fire();
            return null;
        });
        if (selectedRow >= 0) {
            FxHelper.onFx(() -> {
                TableView<?> table = FxHelper.find(app.getStage().getScene().getRoot(), "table");
                table.getSelectionModel().select(selectedRow);
                return null;
            });
        }
        Thread.sleep(tab.equals("Cases") || tab.equals("Report") ? 3400 : 300);
        FxHelper.shot(app.getStage().getScene(), tab.toLowerCase());
    }

    private static void restoreQuestion(App app) throws Exception {
        List<Window> before = FxHelper.onFx(() -> List.copyOf(Window.getWindows()));
        Platform.runLater(() -> {
            Views.Loaded<MainController> main = Views.load("main");
            main.controller().open(app);
            main.controller().askAndRestore(Path.of("themis-backup-2026-12-24.db"));
        });
        Scene question = FxHelper.waitForNewWindow(before, new CompletableFuture<>()).getScene();
        FxHelper.shot(question, "restore");
        FxHelper.onFx(() -> {
            FxHelper.button(question.getRoot(), "Cancel").fire();
            return null;
        });
    }

    private static void fill(Session session) {
        addCase(session, "Meerim Sydykova", "+996700112233", "C-2025-098", Category.CIVIL, CaseStage.DECIDED, 210, "");
        addCase(session, "Daniyar Toktosunov", "+996555908070", "K-2026-009", Category.CRIMINAL, CaseStage.IN_COURT, 95,
            "Ask for the expert report before the next hearing.");
        addCase(session, "Nurgul Bekova", "+996777454545", "F-2026-031", Category.FAMILY, CaseStage.PREPARATION, 40, "");
        addCase(session, "Aibek Asanov", "+996555123456", "C-2026-114", Category.CIVIL, CaseStage.IN_COURT, 33,
            "The lease was signed twice. Bring both originals. The neighbour agreed to be a witness.");
        addCase(session, "Nurgul Bekova", "+996777454545", "L-2026-052", Category.LABOUR, CaseStage.PREPARATION, 21, "");
        addCase(session, "Tilek Osmonov", "+996500334455", "A-2026-017", Category.ADMINISTRATIVE, CaseStage.PREPARATION, 12, "");
        addCase(session, "Aibek Asanov", "+996555123456", "C-2026-121", Category.CIVIL, CaseStage.FILED, 4, "");

        addHearing(session, "C-2026-114", 1, "09:30", "Pervomaisky district court", "4");
        addHearing(session, "K-2026-009", 1, "14:00", "Leninsky district court", "12");
        addHearing(session, "F-2026-031", 5, "11:15", "Sverdlovsky district court", "2");
        addHearing(session, "L-2026-052", 26, "10:00", "Oktyabrsky district court", "7");
    }

    private static void addCase(Session session, String client, String phone, String number, Category category,
                                CaseStage stage, int daysAgo, String notes) {
        if (session.clients().findAll().stream().noneMatch(c -> c.getFullName().equals(client))) {
            session.clients().save(new Client(0, client, phone));
        }
        int clientId = session.clients().findAll().stream()
            .filter(c -> c.getFullName().equals(client)).findFirst().orElseThrow().getId();
        session.cases().save(
            new LegalCase(0, clientId, "", number, category, stage, TODAY.minusDays(daysAgo), notes));
    }

    private static void addHearing(Session session, String number, int inDays, String time, String court, String room) {
        int caseId = session.cases().findAll().stream()
            .filter(c -> c.getCaseNumber().equals(number)).findFirst().orElseThrow().getId();
        session.hearings().save(
            new Hearing(0, caseId, "", "", TODAY.plusDays(inDays), LocalTime.parse(time), court, room));
    }
}
