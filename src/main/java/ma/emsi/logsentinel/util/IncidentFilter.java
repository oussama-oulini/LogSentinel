package ma.emsi.logsentinel.util;

import java.time.Instant;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.Severity;

/**
 * Search criteria for incidents. Every field is optional; {@code keyword} matches the title or the
 * description, and {@code from}/{@code to} bound the creation date.
 */
public record IncidentFilter(
        IncidentStatus status,
        Severity severity,
        Long analystId,
        String sourceIp,
        String keyword,
        Instant from,
        Instant to,
        Integer page,
        Integer size) {
    public static final int MAX_PAGE_SIZE = 100;

    public IncidentFilter {
        page = page == null || page < 0 ? 0 : page;
        size = size == null || size <= 0 ? 20 : Math.min(size, MAX_PAGE_SIZE);
        sourceIp = sourceIp == null || sourceIp.isBlank() ? null : sourceIp.strip();
        keyword = keyword == null || keyword.isBlank() ? null : keyword.strip();
    }

    public static IncidentFilter all() {
        return new IncidentFilter(null, null, null, null, null, null, null, 0, 20);
    }

    /** The same criteria, limited to the incidents assigned to {@code id}. */
    public IncidentFilter withAnalystId(Long id) {
        return new IncidentFilter(status, severity, id, sourceIp, keyword, from, to, page, size);
    }

    public int offset() {
        return page * size;
    }
}
