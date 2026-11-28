package org.delcom.ifs25048springboottravelplanner.adapter.presenter;
import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class BudgetPresenterTest {
    private Trip trip(TravelStyle style, long budget) {
        return new Trip(1L,1L,"Trip",LocalDate.of(2026,12,19),LocalDate.of(2026,12,22),style,"Summary","Hari 1: Visit",BigDecimal.valueOf(budget),"Bag","Tips",null,null,null);
    }
    @Test void totalAndAverage() {
        var s=BudgetPresenter.summarize(List.of(trip(TravelStyle.BUDGET,2500000),trip(TravelStyle.RELAXED,5000000)));
        assertEquals(2,s.count()); assertEquals(new BigDecimal("7500000"),s.total()); assertEquals(new BigDecimal("3750000"),s.average());
    }
    @Test void breakdown() {
        var s=BudgetPresenter.summarize(List.of(trip(TravelStyle.BUDGET,2500000),trip(TravelStyle.RELAXED,5000000)));
        assertEquals(new BigDecimal("33.33"),s.styles().get(0).percent()); assertEquals(new BigDecimal("66.67"),s.styles().get(1).percent()); assertEquals(0,s.styles().get(2).count());
    }
    @Test void emptySelection() {
        var s=BudgetPresenter.summarize(List.of()); assertEquals(0,s.count()); assertEquals(BigDecimal.ZERO,s.total()); assertEquals(BigDecimal.ZERO,s.average()); assertTrue(s.styles().stream().allMatch(r->r.percent().signum()==0));
    }
    @Test void zeroBudget() {
        var s=BudgetPresenter.summarize(List.of(trip(TravelStyle.ADVENTURE,0))); assertEquals(1,s.count()); assertEquals(BigDecimal.ZERO,s.styles().get(2).percent());
    }
    @Test void dailyBudget() {
        assertEquals(new BigDecimal("625000"),BudgetPresenter.dailyBudget(trip(TravelStyle.BUDGET,2500000))); assertEquals(new BigDecimal("3"),BudgetPresenter.dailyBudget(trip(TravelStyle.BUDGET,10)));
    }
}
