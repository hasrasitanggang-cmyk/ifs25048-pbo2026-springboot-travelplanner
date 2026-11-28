package org.delcom.ifs25048springboottravelplanner.domain.repository;

import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import java.util.Set;
public interface IPackingRepository {
    Set<Integer> checked(Long tripId, String revision) throws DomainException;
    void setChecked(Long tripId, String revision, int index, boolean checked) throws DomainException;
    void reset(Long tripId, String revision) throws DomainException;
}
