package kg.ecla.themis.controller;

import java.util.Comparator;
import java.util.function.Consumer;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Window;
import kg.ecla.themis.Session;
import kg.ecla.themis.columns.StageColumn;
import kg.ecla.themis.model.CaseStage;
import kg.ecla.themis.model.Category;
import kg.ecla.themis.model.LegalCase;

/** The Cases section: search, stage filter, the table and the panel of the selected case. */
public class CasesController implements DataScreen {
    private static final String ALL_STAGES = "All stages";

    @FXML private TextField searchField;
    @FXML private ComboBox<String> stageFilter;
    @FXML private TableView<LegalCase> table;
    @FXML private TableColumn<LegalCase, String> clientColumn;
    @FXML private TableColumn<LegalCase, Category> categoryColumn;
    @FXML private Label emptyLabel;

    @FXML private Label hintLabel;
    @FXML private Node detailsPanel;
    @FXML private Label numberLabel;
    @FXML private Label clientLabel;
    @FXML private StageColumn stageColumn;
    @FXML private Label stageLabel;
    @FXML private TextArea notesArea;

    private final ObservableList<LegalCase> allCases = FXCollections.observableArrayList();
    private final FilteredList<LegalCase> foundCases = new FilteredList<>(allCases);
    private Session session;

    @FXML
    private void initialize() {
        // all cases -> only the found ones -> sorted by the header the user clicked
        SortedList<LegalCase> sortedCases = new SortedList<>(foundCases);
        sortedCases.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sortedCases);
        table.setRowFactory(view -> createRow());
        table.getSelectionModel().selectedItemProperty().addListener((property, old, now) -> showDetails(now));
        clientColumn.setComparator(String.CASE_INSENSITIVE_ORDER);
        categoryColumn.setComparator(Comparator.comparing(Category::toString));

        stageFilter.getItems().add(ALL_STAGES);
        for (CaseStage stage : CaseStage.values()) {
            stageFilter.getItems().add(stage.toString());
        }
        stageFilter.setValue(ALL_STAGES);
        stageFilter.valueProperty().addListener(value -> applyFilter());
        searchField.textProperty().addListener(text -> applyFilter());
        showDetails(null);
    }

    @Override
    public void open(Session session) {
        this.session = session;
        refresh();
    }

    /** The rule of the search: part of the case number or of the client name, in any case. */
    static boolean matches(LegalCase legalCase, String search) {
        String text = search.strip().toLowerCase();
        return legalCase.getCaseNumber().toLowerCase().contains(text)
            || legalCase.getClientName().toLowerCase().contains(text);
    }

    private boolean hasChosenStage(LegalCase legalCase) {
        String chosen = stageFilter.getValue();
        return chosen.equals(ALL_STAGES) || chosen.equals(legalCase.getStage().toString());
    }

    @FXML
    private void addCase() {
        if (hasClients() || addFirstClient()) {
            openForm("Add case", null);
        }
    }

    @FXML
    private void editCase() {
        openForm("Edit case", selected());
    }

    @FXML
    private void deleteCase() {
        LegalCase legalCase = selected();
        long hearings = session.hearings().findAll().stream()
            .filter(hearing -> hearing.getCaseId() == legalCase.getId())
            .count();
        if (Dialogs.confirm(window(), "Delete case " + legalCase.getCaseNumber() + "?",
                describeDeletion(legalCase, hearings), "Delete case")) {
            delete(legalCase);
        }
    }

    static String describeDeletion(LegalCase legalCase, long hearings) {
        String lost = switch ((int) hearings) {
            case 0 -> "It has no hearings.";
            case 1 -> "Its 1 hearing will be deleted too.";
            default -> "Its " + hearings + " hearings will be deleted too.";
        };
        return "Client: " + legalCase.getClientName() + ". " + lost + " This cannot be undone.";
    }

    void delete(LegalCase legalCase) {
        session.cases().delete(legalCase.getId());
        refresh();
    }

    private boolean hasClients() {
        return !session.clients().findAll().isEmpty();
    }

    /** Every case belongs to a client, so without clients the case form is useless. */
    private boolean addFirstClient() {
        if (!Dialogs.confirm(window(), "There are no clients yet",
                "Every case belongs to a client. Add the client first, then the case.", "Add client")) {
            return false;
        }
        Consumer<ClientFormController> prepare = form -> form.open(session, null, saved -> { });
        Dialogs.openForm(window(), "client-form", "Add client", prepare);
        return hasClients(); // the user could close the form without saving
    }

    private void openForm(String title, LegalCase edited) {
        Consumer<CaseFormController> prepare = form -> form.open(session, edited, this::showSaved);
        Dialogs.openForm(window(), "case-form", title, prepare);
    }

    void showSaved(LegalCase saved) {
        refresh();
        select(saved.getCaseNumber());
    }

    /** Reads the cases again. The search text, the stage filter and the selected case stay. */
    private void refresh() {
        String selectedNumber = selectedNumber();
        allCases.setAll(session.cases().findAll());
        updateEmptyLabel();
        select(selectedNumber);
    }

    private void applyFilter() {
        String selectedNumber = selectedNumber();
        foundCases.setPredicate(legalCase -> matches(legalCase, searchField.getText()) && hasChosenStage(legalCase));
        updateEmptyLabel();
        select(selectedNumber);
    }

    private void updateEmptyLabel() {
        emptyLabel.setText(allCases.isEmpty()
            ? "No cases yet. Add the first one with the button above."
            : "No case matches this search and stage.");
    }

    /** Selects the case with this number (numbers are unique), or nothing if it is not in the table. */
    private void select(String caseNumber) {
        table.getSelectionModel().clearSelection();
        for (LegalCase legalCase : table.getItems()) {
            if (legalCase.getCaseNumber().equals(caseNumber)) {
                table.getSelectionModel().select(legalCase);
                table.scrollTo(legalCase);
            }
        }
    }

    private LegalCase selected() {
        return table.getSelectionModel().getSelectedItem();
    }

    private String selectedNumber() {
        return selected() == null ? null : selected().getCaseNumber();
    }

    /** Fills the panel on the right. null means that no case is selected. */
    private void showDetails(LegalCase legalCase) {
        hintLabel.setVisible(legalCase == null);
        detailsPanel.setVisible(legalCase != null);
        stageColumn.setStage(legalCase == null ? null : legalCase.getStage());
        if (legalCase != null) {
            numberLabel.setText(legalCase.getCaseNumber());
            clientLabel.setText(legalCase.getClientName());
            stageLabel.setText(legalCase.getStage().toString());
            notesArea.setText(legalCase.getNotes());
        }
    }

    private TableRow<LegalCase> createRow() {
        TableRow<LegalCase> row = new TableRow<>();
        row.setOnMouseClicked(click -> {
            if (click.getClickCount() == 2 && !row.isEmpty()) {
                openForm("Edit case", row.getItem());
            }
        });
        return row;
    }

    private Window window() {
        return table.getScene().getWindow();
    }
}
