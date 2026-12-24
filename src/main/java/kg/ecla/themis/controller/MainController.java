package kg.ecla.themis.controller;

import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;
import kg.ecla.themis.App;
import kg.ecla.themis.db.DataException;

/** The main window: the header with navigation, backup, restore and logout, and one section below it. */
public class MainController implements AppScreen {
    @FXML private ToggleButton casesTab;
    @FXML private StackPane content;

    private App app;

    @Override
    public void open(App app) {
        this.app = app;
        casesTab.fire(); // the same as a click: Cases is the first section
    }

    @FXML
    private void openSection(ActionEvent event) {
        ToggleButton tab = (ToggleButton) event.getSource();
        tab.setSelected(true); // a second click on the current tab would switch it off
        show((String) tab.getUserData());
    }

    /** The section is loaded again every time, so it always shows the current data. */
    private void show(String section) {
        Views.Loaded<DataScreen> loaded = Views.load(section);
        content.getChildren().setAll(loaded.root());
        loaded.controller().open(app.getSession());
    }

    @FXML
    private void chooseBackupFile() {
        FileChooser chooser = fileChooser("Back up");
        chooser.setInitialFileName(backupName(LocalDate.now()));
        File file = chooser.showSaveDialog(app.getStage());
        if (file != null) { // null means the user pressed Cancel
            backUpTo(file.toPath());
        }
    }

    void backUpTo(Path target) {
        try {
            app.getDatabase().backupTo(target);
        } catch (DataException e) {
            Dialogs.error(app.getStage(), e.getMessage());
            return;
        }
        Dialogs.info(app.getStage(), "Backup saved",
            target.getFileName() + "\n\nThis backup opens only with the password you use now. Keep both safe.");
    }

    @FXML
    private void chooseFileToRestore() {
        File file = fileChooser("Restore").showOpenDialog(app.getStage());
        if (file != null) {
            askAndRestore(file.toPath());
        }
    }

    void askAndRestore(Path source) {
        boolean agreed = Dialogs.confirm(app.getStage(), "Replace the current data?",
            "All clients, cases and hearings you see now will be replaced with the data from "
                + source.getFileName() + ". After that, log in with the password of that backup.",
            "Replace data");
        if (agreed) {
            restoreFrom(source);
        }
    }

    /** After a restore the old key does not fit the new data, so the user has to log in again. */
    void restoreFrom(Path source) {
        try {
            app.getDatabase().restoreFrom(source);
        } catch (DataException e) {
            Dialogs.error(app.getStage(), e.getMessage());
            return;
        }
        app.showStart();
    }

    /** App closes the session: the key is dropped, and this window goes away with its data. */
    @FXML
    private void logOut() {
        app.showStart();
    }

    static String backupName(LocalDate day) {
        return "themis-backup-" + day + ".db";
    }

    private static FileChooser fileChooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Themis backup", "*.db"));
        return chooser;
    }
}
