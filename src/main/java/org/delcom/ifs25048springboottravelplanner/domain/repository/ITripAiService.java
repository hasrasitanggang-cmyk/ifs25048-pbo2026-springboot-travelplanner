package org.delcom.ifs25048springboottravelplanner.domain.repository;

import org.delcom.ifs25048springboottravelplanner.domain.entity.AiGeneratedTrip;
import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;

public interface ITripAiService {
    AiGeneratedTrip generateTrip(String prompt) throws DomainException;
}
