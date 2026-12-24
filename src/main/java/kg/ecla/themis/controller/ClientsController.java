package kg.ecla.themis.controller;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Window;
import kg.ecla.themis.Session;
import kg.ecla.themis.model.Client;
import kg.ecla.themis.model.LegalCase;

/** The Clients section: search, add, edit and delete. */
public class ClientsController implements DataScreen {
    @FXML private TextField searchField;
    @FXML private Button editButton;
    @FXML private Button deleteButton;
    @FXML private TableView<Client> table;
    @FXML private TableColumn<Client, String> nameColumn;
    @FXML private TableColumn<Client, Integer> casesColumn;
    @FXML private Label emptyLabel;

    private final ObservableList<Client> allClients = FXCollections.observableArrayList();
    private final FilteredList<Client> foundClients = new FilteredList<>(allClients);
    private final Map<Integer, Integer> caseCounts = new HashMap<>(); // client id -> number of cases
    private Session session;

    @FXML
    private void initialize() {
        // all clients -> only the found ones -> sorted by the header the user clicked
        SortedList<Client> sortedClients = new SortedList<>(foundClients);
        sortedClients.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sortedClients);
        table.setRowFactory(view -> createRow());
        nameColumn.setComparator(String.CASE_INSENSITIVE_ORDER);
        casesColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(countCases(cell.getValue())));

        var nothingSelected = Bindings.isNull(table.getSelectionModel().selectedItemProperty());
        editButton.disableProperty().bind(nothingSelected);
        deleteButton.disableProperty().bind(nothingSelected);
        searchField.textProperty().addListener(text -> applySearch());
    }

    @Override
    public void open(Session session) {
        this.session = session;
        refresh();
    }

    /** The rule of the search: part of the name in any case, or part of the phone. */
    static boolean matches(Client client, String search) {
        String text = search.strip().toLowerCase();
        String phone = ClientFormController.tidyPhone(text);
        return client.getFullName().toLowerCase().contains(text)
            || !phone.isEmpty() && client.getPhone().contains(phone);
    }

    @FXML
    private void addClient() {
        openForm("Add client", null);
    }

    @FXML
    private void editClient() {
        openForm("Edit client", selected());
    }

    @FXML
    private void deleteClient() {
        Client client = selected();
        int cases = session.clients().countCases(client.getId());
        if (cases > 0) {
            Dialogs.info(window(), "This client cannot be deleted", client.getFullName() + " has "
                + (cases == 1 ? "1 case" : cases + " cases") + ". Delete the cases or move them to another client first.");
        } else if (Dialogs.confirm(window(), "Delete " + client.getFullName() + "?",
                "The name and the phone will be deleted. This cannot be undone.", "Delete client")) {
            delete(client);
        }
    }

    void delete(Client client) {
        session.clients().delete(client.getId());
        refresh();
    }

    private void openForm(String title, Client edited) {
        Consumer<ClientFormController> prepare = form -> form.open(session, edited, this::showSaved);
        Dialogs.openForm(window(), "client-form", title, prepare);
    }

    /** The database gives a new client the highest id, so after adding we select that one. */
    void showSaved(Client saved) {
        refresh();
        int newestId = allClients.stream().mapToInt(Client::getId).max().orElse(0);
        select(saved.getId() == 0 ? newestId : saved.getId());
    }

    /** Reads the data again. The search text and the selected client stay. */
    private void refresh() {
        int selectedId = selectedId();
        caseCounts.clear();
        for (LegalCase legalCase : session.cases().findAll()) {
            caseCounts.merge(legalCase.getClientId(), 1, Integer::sum);
        }
        allClients.setAll(session.clients().findAll());
        updateEmptyLabel();
        select(selectedId);
    }

    private void applySearch() {
        int selectedId = selectedId();
        foundClients.setPredicate(client -> matches(client, searchField.getText()));
        updateEmptyLabel();
        select(selectedId);
    }

    private void updateEmptyLabel() {
        emptyLabel.setText(allClients.isEmpty()
            ? "No clients yet. Add the first one with the button above."
            : "No client matches this search.");
    }

    /** Selects the client with this id, or nobody if it is not in the table. */
    private void select(int id) {
        table.getSelectionModel().clearSelection();
        for (Client client : table.getItems()) {
            if (client.getId() == id) {
                table.getSelectionModel().select(client);
                table.scrollTo(client);
            }
        }
    }

    private Client selected() {
        return table.getSelectionModel().getSelectedItem();
    }

    private int selectedId() {
        return selected() == null ? 0 : selected().getId();
    }

    private int countCases(Client client) {
        return caseCounts.getOrDefault(client.getId(), 0);
    }

    private TableRow<Client> createRow() {
        TableRow<Client> row = new TableRow<>();
        row.setOnMouseClicked(click -> {
            if (click.getClickCount() == 2 && !row.isEmpty()) {
                openForm("Edit client", row.getItem());
            }
        });
        return row;
    }

    private Window window() {
        return table.getScene().getWindow();
    }
}
