package kg.ecla.themis.model;

import java.time.LocalDate;
import java.time.LocalTime;

public class Hearing {
    private final int id; // 0 for a hearing that is not saved yet
    private final int caseId;
    private final String caseNumber; // from legal_case through a JOIN
    private final String clientName; // from client through a JOIN
    private final LocalDate date;
    private final LocalTime time;
    private final String court;
    private final String room;

    public Hearing(int id, int caseId, String caseNumber, String clientName, LocalDate date,
                   LocalTime time, String court, String room) {
        this.id = id;
        this.caseId = caseId;
        this.caseNumber = caseNumber;
        this.clientName = clientName;
        this.date = date;
        this.time = time;
        this.court = court;
        this.room = room;
    }

    public int getId() {
        return id;
    }

    public int getCaseId() {
        return caseId;
    }

    public String getCaseNumber() {
        return caseNumber;
    }

    public String getClientName() {
        return clientName;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getTime() {
        return time;
    }

    public String getCourt() {
        return court;
    }

    public String getRoom() {
        return room;
    }
}
