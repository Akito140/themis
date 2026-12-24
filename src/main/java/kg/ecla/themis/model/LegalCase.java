package kg.ecla.themis.model;

import java.time.LocalDate;

public class LegalCase {
    private final int id; // 0 for a case that is not saved yet
    private final int clientId;
    private final String clientName; // comes from the client table through a JOIN
    private final String caseNumber;
    private final Category category;
    private final CaseStage stage;
    private final LocalDate openedOn;
    private final String notes;

    public LegalCase(int id, int clientId, String clientName, String caseNumber, Category category,
                     CaseStage stage, LocalDate openedOn, String notes) {
        this.id = id;
        this.clientId = clientId;
        this.clientName = clientName;
        this.caseNumber = caseNumber;
        this.category = category;
        this.stage = stage;
        this.openedOn = openedOn;
        this.notes = notes;
    }

    public int getId() {
        return id;
    }

    public int getClientId() {
        return clientId;
    }

    public String getClientName() {
        return clientName;
    }

    public String getCaseNumber() {
        return caseNumber;
    }

    public Category getCategory() {
        return category;
    }

    public CaseStage getStage() {
        return stage;
    }

    public LocalDate getOpenedOn() {
        return openedOn;
    }

    public String getNotes() {
        return notes;
    }

    @Override
    public String toString() {
        return caseNumber + ", " + clientName; // shown in the case list of the hearing form
    }
}
