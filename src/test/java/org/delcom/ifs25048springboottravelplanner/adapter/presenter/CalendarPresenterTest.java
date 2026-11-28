package org.delcom.ifs25048springboottravelplanner.adapter.presenter;
import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class CalendarPresenterTest {
    private Trip trip(long id,String start,String end) {
        return new Trip(id,1L,"Trip "+id,LocalDate.parse(start),LocalDate.parse(end),TravelStyle.BUDGET,"Summary","Hari 1: Visit",BigDecimal.TEN,"Bag","Tips",null,null,null);
    }
    @Test void mondayFirst() {
        assertEquals(0,CalendarPresenter.leadingDays(YearMonth.of(2027,2)));
        assertEquals(1,CalendarPresenter.leadingDays(YearMonth.of(2026,12)));
    }
    @Test void inclusiveAcrossMonths() {
        Trip t=trip(1,"2026-12-30","2027-01-02");
        assertEquals(List.of(t),CalendarPresenter.onDate(List.of(t),LocalDate.of(2026,12,30)));
        assertEquals(List.of(t),CalendarPresenter.onDate(List.of(t),LocalDate.of(2027,1,2)));
        assertEquals(List.of(t),CalendarPresenter.onDate(List.of(t),LocalDate.of(2027,1,1)));
        assertTrue(CalendarPresenter.onDate(List.of(t),LocalDate.of(2026,12,29)).isEmpty());
        assertTrue(CalendarPresenter.onDate(List.of(t),LocalDate.of(2027,1,3)).isEmpty());
    }
    @Test void overlappingTrips() {
        Trip a=trip(1,"2026-12-19","2026-12-22"), b=trip(2,"2026-12-20","2026-12-21");
        assertEquals(List.of(a,b),CalendarPresenter.onDate(List.of(b,a),LocalDate.of(2026,12,20)));
    }
    @Test void nextDepartureAndEmpty() {
        Trip a=trip(1,"2026-12-19","2026-12-22"), b=trip(2,"2027-02-15","2027-02-19");
        assertEquals(a,CalendarPresenter.nextTrip(List.of(b,a),LocalDate.of(2026,11,28)).orElseThrow());
        assertEquals(b,CalendarPresenter.nextTrip(List.of(a,b),LocalDate.of(2026,12,19)).orElseThrow());
        assertTrue(CalendarPresenter.nextTrip(List.of(a),LocalDate.of(2026,12,23)).isEmpty());
    }
    @Test void countdownAndDayNumber() {
        Trip t=trip(1,"2026-12-19","2026-12-22");
        assertEquals(21,CalendarPresenter.daysUntil(LocalDate.of(2026,11,28),t.startDate()));
        assertEquals(1,CalendarPresenter.dayNumber(t,t.startDate()));
        assertEquals(4,CalendarPresenter.dayNumber(t,t.endDate()));
    }
}
