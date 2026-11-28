package org.delcom.ifs25048springboottravelplanner.adapter.repository;

import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.*;
import org.delcom.ifs25048springboottravelplanner.domain.repository.ITripRepository;
import javax.sql.DataSource;
import java.sql.*;
import java.time.*;
import java.util.*;

public final class JdbcTripRepository implements ITripRepository {
    private final DataSource dataSource;
    private static final String ORDER = " ORDER BY created_at DESC, id DESC";
    public JdbcTripRepository(DataSource dataSource) { this.dataSource = Objects.requireNonNull(dataSource); }
    @Override public Trip save(Trip trip) throws DomainException {
        if (trip == null) throw new ValidationException("Trip is required.");
        boolean insert = trip.id() == null;
        String sql = insert ? "INSERT INTO trips(destination,start_date,end_date,style,summary,itinerary,estimated_budget,packing_list,tips,cover_path,updated_at,user_id,created_at) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)"
            : "UPDATE trips SET destination=?,start_date=?,end_date=?,style=?,summary=?,itinerary=?,estimated_budget=?,packing_list=?,tips=?,cover_path=?,updated_at=? WHERE id=? AND user_id=?";
        try (var c = dataSource.getConnection();
             var p = insert ? c.prepareStatement(sql, new String[]{"id"}) : c.prepareStatement(sql)) {
            p.setString(1,trip.destination()); p.setObject(2,trip.startDate()); p.setObject(3,trip.endDate());
            p.setString(4,trip.style().name()); p.setString(5,trip.summary()); p.setString(6,trip.itinerary());
            p.setBigDecimal(7,trip.estimatedBudget()); p.setString(8,trip.packingList()); p.setString(9,trip.tips());
            p.setString(10,trip.coverPath()); p.setObject(11,trip.updatedAt().atOffset(ZoneOffset.UTC));
            if (insert) { p.setLong(12,trip.userId()); p.setObject(13,trip.createdAt().atOffset(ZoneOffset.UTC)); }
            else { p.setLong(12,trip.id()); p.setLong(13,trip.userId()); }
            if (p.executeUpdate() != 1) throw new EntityNotFoundException("Trip not found: " + trip.id());
            Long id = trip.id();
            if (insert) {
                try (var keys = p.getGeneratedKeys()) {
                    if (!keys.next()) throw new DomainException("Database did not return a trip ID.");
                    id = keys.getLong(1);
                }
            }
            // Return the persisted record: owner and created_at are never changed by an update.
            return query(c,"SELECT * FROM trips WHERE id=?",id).stream().findFirst()
                .orElseThrow(() -> new EntityNotFoundException("Saved trip not found."));
        } catch (SQLException e) { throw new DomainException("Unable to save trip.", e); }
    }
    @Override public Optional<Trip> findById(Long id) throws DomainException {
        if (id == null) return Optional.empty();
        return query("SELECT * FROM trips WHERE id=?",id).stream().findFirst();
    }
    @Override public List<Trip> findAll() throws DomainException { return query("SELECT * FROM trips"+ORDER); }
    @Override public List<Trip> findByUserId(Long userId) throws DomainException {
        if (userId == null) return List.of();
        return query("SELECT * FROM trips WHERE user_id=?"+ORDER,userId);
    }
    private List<Trip> query(String sql,Object... args) throws DomainException {
        try (var c = dataSource.getConnection()) { return query(c,sql,args); }
        catch (SQLException e) { throw new DomainException("Unable to read trips.",e); }
    }
    private List<Trip> query(Connection c,String sql,Object... args) throws SQLException {
        try (var p = c.prepareStatement(sql)) {
            for (int i=0;i<args.length;i++) p.setObject(i+1,args[i]);
            try (var r=p.executeQuery()) {
                List<Trip> trips=new ArrayList<>();
                while(r.next()) trips.add(new Trip(r.getLong("id"),r.getLong("user_id"),r.getString("destination"),
                        r.getObject("start_date",LocalDate.class),r.getObject("end_date",LocalDate.class),
                        TravelStyle.valueOf(r.getString("style")),r.getString("summary"),r.getString("itinerary"),
                        r.getBigDecimal("estimated_budget"),r.getString("packing_list"),r.getString("tips"),r.getString("cover_path"),
                        r.getObject("created_at",OffsetDateTime.class).toInstant(),r.getObject("updated_at",OffsetDateTime.class).toInstant()));
                return List.copyOf(trips);
            }
        }
    }
    @Override public void deleteById(Long id) throws DomainException {
        if (id == null) throw new EntityNotFoundException("Trip not found.");
        try (var c=dataSource.getConnection();var p=c.prepareStatement("DELETE FROM trips WHERE id=?")) {
            p.setLong(1,id);
            if(p.executeUpdate()==0) throw new EntityNotFoundException("Trip not found: "+id);
        } catch(SQLException e) { throw new DomainException("Unable to delete trip.",e); }
    }
}
