package org.delcom.ifs25048springboottravelplanner.domain.repository;

import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import java.util.List;
import java.util.Optional;

public interface IRepository<T, ID> {
    // Insert for a null ID, update for an existing ID. Missing update ID must fail.
    T save(T entity) throws DomainException;
    Optional<T> findById(ID id) throws DomainException;
    List<T> findAll() throws DomainException;
    void deleteById(ID id) throws DomainException;
}
