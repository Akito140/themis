package kg.ecla.themis.model;

/** The four stages of a case, in order. On screen each stage is one drum of the column. */
public enum CaseStage {
    FILED("Filed"),
    PREPARATION("Preparation"),
    IN_COURT("In court"),
    DECIDED("Decided");

    private final String title;

    CaseStage(String title) {
        this.title = title;
    }

    @Override
    public String toString() {
        return title;
    }
}
