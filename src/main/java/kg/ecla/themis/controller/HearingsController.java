package kg.ecla.themis.controller;

import java.time.LocalDateTime;
import java.util.List;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.stage.Window;
import kg.ecla.themis.Session;
import kg.ecla.themis.model.Hearing;

/** The list of court hearings: upcoming, past or all of them. */
public class HearingsController implements DataScreen {
    @FXML private ToggleButton upcomingTab;
    @FXML private ToggleButton pastTab;
    @FXML private Button editButton;
    @FXML private Button deleteButton;
    @FXML private TableView<Hearing> table;
    @FXML private Label emptyText;

    private Session session;

    @FXML
    private void initialize() {
        var nothingSelected = table.getSelectionModel().selectedItemProperty().isNull();
        editButton.disableProperty().bind(nothingSelected);
        deleteButton.disableProperty().bind(nothingSelected);
        table.setRowFactory(view -> newRow());
    }

    @Override
    public void open(Session session) {
        this.session = session;
        refresh();
    }

    @FXML
    private void changePeriod(ActionEvent event) {
        ((ToggleButton) event.getSource()).setSelected(true); // a second click would switch the tab off
        refresh();
    }

    @FXML
    private void add() {
        if (session.cases().findAll().isEmpty()) {
            Dialogs.info(window(), "Add a case first",
                "Every hearing belongs to a case, and there are no cases yet. Open Cases and add one.");
            return;
        }
        openForm("Add hearing", null);
    }

    @FXML
    private void edit() {
        openForm("Edit hearing", selected());
    }

    @FXML
    private void delete() {
        Hearing hearing = selected();
        String details = hearing.getDate() + " at " + hearing.getTime() + ", case " + hearing.getCaseNumber()
            + ", " + hearing.getCourt() + ". This cannot be undone.";
        if (Dialogs.confirm(window(), "Delete this hearing?", details, "Delete hearing")) {
            session.hearings().delete(hearing.getId());
            refresh();
        }
    }

    /** hearing is null for a new one. */
    private void openForm(String title, Hearing hearing) {
        Dialogs.openForm(window(), "hearing-form", title,
            (HearingFormController form) -> form.prepare(session, hearing));
        refresh(); // the form is closed now, the list may have changed
    }

    private void refresh() {
        table.getItems().setAll(chosenPeriod(session.hearings().findAll(), LocalDateTime.now()));
        table.sort(); // keeps the order the user chose with a click on a column header
        emptyText.setText(emptyMessage());
    }

    private List<Hearing> chosenPeriod(List<Hearing> all, LocalDateTime now) {
        if (upcomingTab.isSelected()) {
            return all.stream().filter(hearing -> !isPast(hearing, now)).toList();
        }
        if (pastTab.isSelected()) {
            return all.stream().filter(hearing -> isPast(hearing, now)).toList().reversed(); // the latest first
        }
        return all;
    }

    private String emptyMessage() {
        if (upcomingTab.isSelected()) {
            return "No upcoming hearings";
        }
        return pastTab.isSelected() ? "No past hearings" : "No hearings yet";
    }

    private static boolean isPast(Hearing hearing, LocalDateTime now) {
        return hearing.getDate().atTime(hearing.getTime()).isBefore(now);
    }

    /** A row that opens the form on double click. Empty rows below the list do nothing. */
    private TableRow<Hearing> newRow() {
        TableRow<Hearing> row = new TableRow<>();
        row.setOnMouseClicked(click -> {
            if (click.getClickCount() == 2 && !row.isEmpty()) {
                edit();
            }
        });
        return row;
    }

    private Hearing selected() {
        return table.getSelectionModel().getSelectedItem();
    }

    private Window window() {
        return table.getScene().getWindow();
    }
}
