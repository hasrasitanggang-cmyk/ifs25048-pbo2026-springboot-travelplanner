package org.delcom.ifs25048springboottravelplanner.domain.repository;

import org.delcom.ifs25048springboottravelplanner.domain.entity.User;
import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import java.util.Optional;

public interface IUserRepository extends IRepository<User, Long> {
    Optional<User> findByUsername(String username) throws DomainException;
}
