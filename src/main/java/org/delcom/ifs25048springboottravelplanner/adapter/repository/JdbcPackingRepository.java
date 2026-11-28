package org.delcom.ifs25048springboottravelplanner.adapter.repository;

import org.delcom.ifs25048springboottravelplanner.domain.repository.IPackingRepository;
import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.*;

public final class JdbcPackingRepository implements IPackingRepository {
    private final DataSource ds;
    public JdbcPackingRepository(DataSource ds) { this.ds = Objects.requireNonNull(ds); }
    public Set<Integer> checked(Long id, String rev) throws DomainException {
        Set<Integer> result = new HashSet<>();
        try (var c=ds.getConnection(); var p=c.prepareStatement("SELECT item_index FROM packing_progress WHERE trip_id=? AND list_revision=?")) {
            p.setLong(1,id); p.setString(2,rev);
            try(var r=p.executeQuery()){while(r.next()) result.add(r.getInt(1));}
            return Set.copyOf(result);
        } catch(SQLException e){throw new DomainException("Unable to read packing progress.",e);}
    }
    public void setChecked(Long id,String rev,int index,boolean checked) throws DomainException {
        String sql = checked ? "INSERT INTO packing_progress(trip_id,list_revision,item_index) VALUES(?,?,?)" : "DELETE FROM packing_progress WHERE trip_id=? AND list_revision=? AND item_index=?";
        try(var c=ds.getConnection();var p=c.prepareStatement(sql)){
            p.setLong(1,id);p.setString(2,rev);p.setInt(3,index);p.executeUpdate();
        }catch(SQLException e){if(checked && "23505".equals(e.getSQLState()))return;throw new DomainException("Unable to save packing progress.",e);}
    }
    public void reset(Long id,String rev) throws DomainException {
        try(var c=ds.getConnection();var p=c.prepareStatement("DELETE FROM packing_progress WHERE trip_id=? AND list_revision=?")){
            p.setLong(1,id);p.setString(2,rev);p.executeUpdate();
        }catch(SQLException e){throw new DomainException("Unable to reset packing progress.",e);}
    }
}
