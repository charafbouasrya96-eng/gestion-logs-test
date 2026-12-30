package ma.gestionlogs.repository.generic;

import java.util.List;
import java.util.Optional;

public interface IGestion<T, ID> {

    T save(T entity);

    Optional<T> findById(ID id);

    List<T> findAll();

    boolean deleteById(ID id);
}