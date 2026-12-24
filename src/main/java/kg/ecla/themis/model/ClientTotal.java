package kg.ecla.themis.model;

/** One row of the "top clients" report. */
public class ClientTotal {
    private final String clientName;
    private final int cases;

    public ClientTotal(String clientName, int cases) {
        this.clientName = clientName;
        this.cases = cases;
    }

    public String getClientName() {
        return clientName;
    }

    public int getCases() {
        return cases;
    }
}
