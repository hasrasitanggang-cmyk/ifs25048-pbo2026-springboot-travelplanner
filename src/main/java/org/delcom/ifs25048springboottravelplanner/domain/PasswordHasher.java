package org.delcom.ifs25048springboottravelplanner.domain;

import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;

public interface PasswordHasher {
    String hash(String rawPassword) throws DomainException;
    boolean verify(String rawPassword, String passwordHash) throws DomainException;
}
