package org.delcom.ifs25048springboottravelplanner.domain.repository;

import org.delcom.ifs25048springboottravelplanner.domain.entity.Trip;
import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import java.util.List;

public interface ITripRepository extends IRepository<Trip, Long> {
    List<Trip> findByUserId(Long userId) throws DomainException;
}
