package ma.emsi.logsentinel.util;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import ma.emsi.logsentinel.exception.ValidationException;

/**
 * Checks Bean Validation constraints in the service layer and reports them as a {@link
 * ValidationException}, so callers see one exception type with a message per field.
 */
public final class BeanValidator {
    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();

    private BeanValidator() {}

    /** Throws if {@code bean} breaks a constraint of the default group or of {@code groups}. */
    public static <T> T validate(T bean, Class<?>... groups) {
        Validator.requireNonNull(bean, "Object to validate");
        Class<?>[] activeGroups = withDefault(groups);
        Set<ConstraintViolation<T>> violations =
                FACTORY.getValidator().validate(bean, activeGroups);
        if (violations.isEmpty()) {
            return bean;
        }
        Map<String, List<String>> fieldErrors = new LinkedHashMap<>();
        violations.stream()
                .sorted(
                        Comparator.comparing((ConstraintViolation<T> v) -> path(v))
                                .thenComparing(ConstraintViolation::getMessage))
                .forEach(
                        violation ->
                                fieldErrors
                                        .computeIfAbsent(path(violation), key -> new ArrayList<>())
                                        .add(violation.getMessage()));
        String message =
                fieldErrors.entrySet().stream()
                        .map(entry -> entry.getKey() + " " + String.join(", ", entry.getValue()))
                        .collect(Collectors.joining("; ", "Invalid input: ", ""));
        throw new ValidationException(message, fieldErrors);
    }

    private static String path(ConstraintViolation<?> violation) {
        String path = violation.getPropertyPath().toString();
        return path.isEmpty() ? "object" : path;
    }

    private static Class<?>[] withDefault(Class<?>[] groups) {
        if (groups == null || groups.length == 0) {
            return new Class<?>[] {jakarta.validation.groups.Default.class};
        }
        Class<?>[] all = new Class<?>[groups.length + 1];
        all[0] = jakarta.validation.groups.Default.class;
        System.arraycopy(groups, 0, all, 1, groups.length);
        return all;
    }
}
