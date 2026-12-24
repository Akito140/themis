package kg.ecla.themis.db;

/** A database error. App shows it to the user as a short message instead of a stack trace. */
public class DataException extends RuntimeException {
    public DataException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataException(String message) {
        super(message);
    }
}
