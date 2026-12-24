package kg.ecla.themis.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import kg.ecla.themis.Session;
import kg.ecla.themis.columns.StageChart;
import kg.ecla.themis.model.CaseStage;
import kg.ecla.themis.model.ClientTotal;
import kg.ecla.themis.model.Hearing;

/** Three short reports: the next hearings, the cases by stage and the clients with the most cases. */
public class ReportController implements DataScreen {
    private static final int DAYS = 7;
    private static final int TOP_CLIENTS = 5;

    @FXML private Label noHearings;
    @FXML private GridPane hearingRows;
    @FXML private Label noCases;
    @FXML private StageChart stageChart;
    @FXML private Label noClients;
    @FXML private GridPane clientRows;

    @Override
    public void open(Session session) {
        LocalDate today = LocalDate.now();
        showHearings(session.hearings().findBetween(today, today.plusDays(DAYS)));
        showStages(session.cases().countByStage());
        showClients(session.cases().findTopClients(TOP_CLIENTS));
    }

    private void showHearings(List<Hearing> hearings) {
        chooseVisible(hearings.isEmpty(), noHearings, hearingRows);
        for (Hearing hearing : hearings) {
            addRow(hearingRows, hearing.getDate().toString(), hearing.getTime().toString(),
                hearing.getCaseNumber(), hearing.getClientName(), hearing.getCourt(), hearing.getRoom());
        }
    }

    private void showStages(Map<CaseStage, Integer> counts) {
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        chooseVisible(total == 0, noCases, stageChart);
        stageChart.setCounts(counts);
    }

    private void showClients(List<ClientTotal> clients) {
        chooseVisible(clients.isEmpty(), noClients, clientRows);
        for (ClientTotal client : clients) {
            addRow(clientRows, client.getClientName(), String.valueOf(client.getCases()));
        }
    }

    /** Shows either the short text or the data. The hidden one takes no space. */
    private static void chooseVisible(boolean empty, Node text, Node data) {
        text.setVisible(empty);
        text.setManaged(empty);
        data.setVisible(!empty);
        data.setManaged(!empty);
    }

    private static void addRow(GridPane grid, String... values) {
        int row = grid.getRowCount();
        for (int column = 0; column < values.length; column++) {
            Label cell = new Label(values[column]);
            cell.getStyleClass().add("report-cell");
            cell.setMaxWidth(Double.MAX_VALUE); // the line under the cell goes to the next column
            grid.add(cell, column, row);
        }
    }
}
