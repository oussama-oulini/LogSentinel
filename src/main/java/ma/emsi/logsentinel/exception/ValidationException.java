package ma.emsi.logsentinel.exception;

import java.util.List;
import java.util.Map;

/** Invalid input. When it comes from Bean Validation, it also lists the message for each field. */
public class ValidationException extends AppException {
    private final Map<String, List<String>> fieldErrors;

    public ValidationException(String message) {
        this(message, Map.of());
    }

    public ValidationException(String message, Map<String, List<String>> fieldErrors) {
        super(message);
        this.fieldErrors = Map.copyOf(fieldErrors);
    }

    /** Messages by property path (for example {@code "email"}), empty for non-field errors. */
    public Map<String, List<String>> getFieldErrors() {
        return fieldErrors;
    }
}
