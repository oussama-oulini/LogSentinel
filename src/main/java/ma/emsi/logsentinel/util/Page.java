package ma.emsi.logsentinel.util;

import java.util.List;

/**
 * One page of results. The JavaBean getters let JSP views read it, because Expression Language 5
 * (Tomcat 10.1) does not understand record accessors.
 */
public record Page<T>(List<T> content, long totalElements, int page, int size) {
    public List<T> getContent() {
        return content;
    }

    public long getTotalElements() {
        return totalElements;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public int getTotalPages() {
        return size <= 0 ? 0 : (int) ((totalElements + size - 1) / size);
    }

    public boolean isHasPrevious() {
        return page > 0;
    }

    public boolean isHasNext() {
        return page + 1 < getTotalPages();
    }
}
