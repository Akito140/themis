package kg.ecla.themis.model;

public enum Category {
    CIVIL("Civil"),
    FAMILY("Family"),
    LABOUR("Labour"),
    CRIMINAL("Criminal"),
    ADMINISTRATIVE("Administrative");

    private final String title;

    Category(String title) {
        this.title = title;
    }

    @Override
    public String toString() {
        return title;
    }
}
