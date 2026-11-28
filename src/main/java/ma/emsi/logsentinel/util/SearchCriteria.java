package ma.emsi.logsentinel.util;

import java.time.Instant;

public record SearchCriteria(
        String keyword,
        String ipAddress,
        Instant from,
        Instant to,
        Integer page,
        Integer size
) {
    public SearchCriteria {
        page = page == null || page < 0 ? 0 : page;
        size = size == null || size <= 0 ? 20 : size;
    }

    public int offset() {
        return page * size;
    }
}
