package ma.emsi.logsentinel.dao;

import java.util.List;
import java.util.Optional;

public interface CreateOnlyDao<T, ID> extends ReadOnlyDao<T, ID> {
    T save(T entity);
}
