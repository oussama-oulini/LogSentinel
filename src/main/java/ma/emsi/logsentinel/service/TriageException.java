package ma.emsi.logsentinel.service;

public class TriageException extends RuntimeException {
    private final int statusCode;

    public TriageException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public TriageException(int statusCode, String message, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
