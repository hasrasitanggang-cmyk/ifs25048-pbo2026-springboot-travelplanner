package org.delcom.ifs25048springboottravelplanner.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.router.*;
import org.delcom.ifs25048springboottravelplanner.adapter.presenter.CalendarPresenter;
import org.delcom.ifs25048springboottravelplanner.adapter.presenter.TripPresenter;
import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import org.delcom.ifs25048springboottravelplanner.framework.auth.AuthSession;
import org.delcom.ifs25048springboottravelplanner.usecase.TripUseCase;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Route(value = "calendar", layout = MainLayout.class)
@PageTitle("Travel calendar | Green Explorer")
@StyleSheet("context://green-explorer-motion-v3.css")
public class TravelCalendarView extends VerticalLayout implements BeforeEnterObserver {
    private static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM uuuu", Locale.forLanguageTag("id-ID"));
    private final AuthSession auth;
    private final TripUseCase trips;
    private final TripPresenter presenter;
    private final Div calendar = new Div();
    private final Div agenda = new Div();
    private final Div next = new Div();
    private final H3 monthTitle = new H3();
    private final Span monthCount = new Span();
    private YearMonth month = YearMonth.now(ZONE);
    private LocalDate selected = LocalDate.now(ZONE);
    private boolean ready;

    public TravelCalendarView(AuthSession auth, TripUseCase trips, TripPresenter presenter) {
        this.auth = auth; this.trips = trips; this.presenter = presenter;
        addClassName("ge-trip-page"); setWidthFull(); setPadding(false); setSpacing(false);
        Div hero = new Div(); hero.addClassName("ge-admin-hero");
        Span eyebrow = new Span("YOUR WORKSPACE / TRAVEL CALENDAR"); eyebrow.addClassName("ge-hero-eyebrow");
        hero.add(eyebrow, new H2("Make time for adventure."), new Paragraph("Plan ahead, select a date, and discover your daily agenda."));
        next.addClassName("ge-calendar-next");
        Button previous = new Button("Previous", e -> move(-1));
        Button following = new Button("Next", e -> move(1));
        Button today = new Button("Today", e -> {selected = LocalDate.now(ZONE); month = YearMonth.from(selected); refresh();});
        monthTitle.addClassName("ge-card-title");
        Div controls = new Div(previous, monthTitle, following, today); controls.addClassName("ge-calendar-controls");
        monthCount.addClassName("ge-muted-text");
        calendar.addClassName("ge-calendar-grid");
        Div legend = new Div(new Span("Green = travel dates"), new Span("Outline = today"), new Span("Dark green = selected")); legend.addClassName("ge-calendar-legend");
        Div panel = new Div(controls, monthCount, legend, calendar); panel.addClassName("ge-admin-panel");
        agenda.addClassName("ge-admin-panel");
        Div split = new Div(panel, agenda); split.addClassName("ge-calendar-split");
        add(hero, next, split);
    }
    @Override public void beforeEnter(BeforeEnterEvent event) {
        try {
            if (auth.currentUser().isEmpty()) {event.forwardTo(LoginView.class); return;}
            ready = true; refresh();
        } catch (DomainException e) {event.forwardTo(LoginView.class);}
    }
    private void move(int direction) {
        month = month.plusMonths(direction); selected = month.atDay(1); refresh();
    }
    private void refresh() {
        if (!ready) return;
        try {
            List<Trip> own = trips.list(auth.requireUserId(), "", TravelStyleFilter.ALL, TripSortOption.DEPARTURE_ASC);
            LocalDate today = LocalDate.now(ZONE);
            monthTitle.setText(month.format(MONTH));
            long count = own.stream().filter(t -> !t.startDate().isAfter(month.atEndOfMonth()) && !t.endDate().isBefore(month.atDay(1))).count();
            monthCount.setText(count + " journeys this month");
            renderNext(own, today); renderCalendar(own, today); renderAgenda(own);
        } catch (DomainException e) {
            calendar.removeAll(); agenda.removeAll(); next.removeAll(); monthCount.setText("");
            Notification.show("Unable to load calendar. Please sign in again."); UI.getCurrent().navigate(LoginView.class);
        }
    }
    private void renderNext(List<Trip> own, LocalDate today) {
        next.removeAll();
        var upcoming = CalendarPresenter.nextTrip(own, today);
        if (upcoming.isEmpty()) {next.add(new H3("No upcoming journeys"), new Paragraph("Add a future trip to start your countdown.")); return;}
        Trip trip = upcoming.get();
        Span label = new Span("NEXT ESCAPE"); label.addClassName("ge-hero-eyebrow");
        Button jump = new Button("Show departure", e -> {selected = trip.startDate(); month = YearMonth.from(selected); refresh();});
        next.add(label, new H2(CalendarPresenter.daysUntil(today, trip.startDate()) + " hari lagi"), new Paragraph(trip.destination() + " / " + presenter.formatDate(trip.startDate())), jump);
    }
    private void renderCalendar(List<Trip> own, LocalDate today) {
        calendar.removeAll();
        for (String day : new String[]{"Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"}) {
            Span title = new Span(day); title.addClassName("ge-calendar-weekday"); calendar.add(title);
        }
        for (int i = 0; i < CalendarPresenter.leadingDays(month); i++) calendar.add(new Span());
        for (int n = 1; n <= month.lengthOfMonth(); n++) {
            LocalDate date = month.atDay(n);
            List<Trip> active = CalendarPresenter.onDate(own, date);
            Button day = new Button(String.valueOf(n), e -> {selected = date; refresh();});
            day.addClassName("ge-calendar-day");
            if (!active.isEmpty()) day.addClassName("ge-calendar-has-trip");
            if (date.equals(today)) day.addClassName("ge-calendar-today");
            if (date.equals(selected)) day.addClassName("ge-calendar-selected");
            day.getElement().setAttribute("aria-label", presenter.formatDate(date) + ", " + active.size() + " journeys");
            day.getElement().setAttribute("aria-pressed", String.valueOf(date.equals(selected)));
            calendar.add(day);
        }
    }
    private void renderAgenda(List<Trip> own) {
        agenda.removeAll();
        H3 heading = new H3(presenter.formatDate(selected)); heading.addClassName("ge-card-title");
        agenda.add(heading);
        List<Trip> active = CalendarPresenter.onDate(own, selected);
        if (active.isEmpty()) {agenda.add(new Paragraph("Tidak ada agenda perjalanan.")); return;}
        for (Trip t : active) {
            LocalDate date = selected;
            long number = CalendarPresenter.dayNumber(t, date);
            Div row = new Div(new H4(t.destination()), new Span("Hari " + number + " / " + presenter.formatDuration(t)), new Button("View agenda", e -> details(t.id(), date)));
            row.addClassName("ge-calendar-agenda-item"); agenda.add(row);
        }
    }
    private void details(Long id, LocalDate date) {
        try {
            Trip trip = trips.find(auth.requireUserId(), id);
            if (CalendarPresenter.onDate(List.of(trip), date).isEmpty()) {refresh(); return;}
            String prefix = "Hari " + CalendarPresenter.dayNumber(trip, date) + ":";
            String daily = trip.itinerary().lines().map(String::strip).filter(s -> s.regionMatches(true, 0, prefix, 0, prefix.length())).findFirst().orElse("Lihat itinerary lengkap di Overview & journeys.");
            Dialog d = new Dialog(); d.setHeaderTitle(trip.destination()); d.setWidth("min(600px, 94vw)");
            Paragraph plan = new Paragraph(daily); plan.getStyle().set("white-space", "pre-wrap");
            d.add(new H3(presenter.formatDate(date)), new Paragraph(presenter.formatDateRange(trip)), plan, new Paragraph("Estimated trip budget: " + presenter.formatBudget(trip.estimatedBudget())));
            d.getFooter().add(new Button("Close", e -> d.close())); d.open();
        } catch (DomainException e) {Notification.show(e.getMessage()); refresh();}
    }
}
