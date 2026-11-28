package org.delcom.ifs25048springboottravelplanner.adapter.repository;

import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import org.delcom.ifs25048springboottravelplanner.domain.exception.EntityNotFoundException;
import org.delcom.ifs25048springboottravelplanner.domain.exception.ValidationException;
import org.delcom.ifs25048springboottravelplanner.domain.repository.IRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public abstract class InMemoryRepository<T, ID> implements IRepository<T, ID> {
    private final Map<ID, T> entries = new LinkedHashMap<>();

    protected abstract ID idOf(T entity);
    protected abstract ID nextId();
    protected abstract T withId(T entity, ID id);

    protected void validateSave(T entity) throws DomainException { }

    @Override
    public synchronized T save(T entity) throws DomainException {
        if (entity == null) {
            throw new ValidationException("Entity must not be null.");
        }
        ID id = idOf(entity);
        if (id != null && !entries.containsKey(id)) {
            throw new EntityNotFoundException("Entity not found: " + id);
        }
        validateSave(entity);
        T saved = id == null ? withId(entity, nextId()) : entity;
        entries.put(idOf(saved), saved);
        return saved;
    }

    @Override
    public synchronized Optional<T> findById(ID id) {
        return Optional.ofNullable(entries.get(id));
    }

    @Override
    public synchronized List<T> findAll() {
        return List.copyOf(entries.values());
    }

    @Override
    public synchronized void deleteById(ID id) throws DomainException {
        if (entries.remove(id) == null) {
            throw new EntityNotFoundException("Entity not found: " + id);
        }
    }
}
