package ma.emsi.logsentinel.dao;

import java.util.List;
import java.util.Optional;

public interface ReadOnlyDao<T, ID> {
    Optional<T> findById(ID id);

    List<T> findAll();
}
