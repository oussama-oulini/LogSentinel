package ma.emsi.logsentinel.util;

import java.util.List;

public record Page<T>(List<T> content, long totalElements, int page, int size) {
}
