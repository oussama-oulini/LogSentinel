package ma.emsi.logsentinel.detection;

import java.time.Instant;

/**
 * Read access to already stored logs that rule evaluators need. It is answered by database queries,
 * so evaluating a rule never loads the whole log table into memory.
 */
@FunctionalInterface
public interface DetectionContext {
    /** Counts stored LOGIN_FAILED logs from {@code ipAddress} in [{@code from}, {@code to}]. */
    long countFailedLoginsPerIp(String ipAddress, Instant from, Instant to);
}
