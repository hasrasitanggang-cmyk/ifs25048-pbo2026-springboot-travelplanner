package org.delcom.ifs25048springboottravelplanner.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.*;
import org.delcom.ifs25048springboottravelplanner.adapter.presenter.TripPresenter;
import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import org.delcom.ifs25048springboottravelplanner.framework.auth.AuthSession;
import org.delcom.ifs25048springboottravelplanner.usecase.*;
import org.springframework.beans.factory.annotation.Qualifier;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.Executor;

@Route(value = "", layout = MainLayout.class)
@RouteAlias(value = "trips", layout = MainLayout.class)
@PageTitle("Your journeys | Green Explorer")
@StyleSheet("context://green-explorer-motion-v3.css")
public class TripView extends VerticalLayout implements BeforeEnterObserver {
    private final AuthSession auth;
    private final TripUseCase trips;
    private final TripAiUseCase ai;
    private final TripPresenter presenter;
    private final Executor executor;
    private final org.delcom.ifs25048springboottravelplanner.framework.media.ImageManager images;
    private final Div stats = new Div();
    private final Div countdown = new Div();
    private final Div content = new Div();
    private final TextField search = new TextField();
    private final ComboBox<TravelStyleFilter> filter = new ComboBox<>("Travel style");
    private final ComboBox<TripSortOption> sort = new ComboBox<>("Sort by");
    private final H2 greeting = new H2("Every journey starts somewhere.");
    private final Span count = new Span();
    private final Button viewToggle = new Button("Table view");
    private final Div statusFilters = new Div();
    private final java.util.Map<String, Button> statusButtons = new java.util.LinkedHashMap<>();
    private String selectedStatus = "All";
    private boolean tableMode;
    private boolean ready;

    public TripView(AuthSession auth, TripUseCase trips, TripAiUseCase ai, TripPresenter presenter,
                    @Qualifier("applicationTaskExecutor") Executor executor,
                    org.delcom.ifs25048springboottravelplanner.framework.media.ImageManager images) {
        this.auth = auth; this.trips = trips; this.ai = ai; this.presenter = presenter; this.executor = executor; this.images = images;
        addClassName("ge-trip-page"); setWidthFull(); setPadding(false); setSpacing(false);
        Div hero = new Div(); hero.addClassName("ge-trip-hero");
        Span eyebrow = new Span("GREEN EXPLORER / YOUR TRAVEL STUDIO"); eyebrow.addClassName("ge-hero-eyebrow");
        greeting.addClassName("ge-trip-heading");
        Paragraph intro = new Paragraph("Dream up a destination, build your itinerary, and travel with intention.");
        Button generate = primary("Generate with AI", () -> new TripAiDialog(auth, ai, trips, executor, this::refresh).open());
        Button manual = new Button("+ New journey", e -> edit(null)); manual.addClassName("ge-hero-secondary");
        Button replay = new Button("Replay animation", e -> getElement().executeJs(
            "if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return; " +
            "this.classList.add('ge-motion-reset'); void this.offsetWidth; " +
            "this.classList.remove('ge-motion-reset');"));
        replay.addClassName("ge-motion-replay");
        replay.getElement().setAttribute("title", "Motion v3 - replay dashboard animations (respects reduced motion)");
        Div actions = new Div(generate, manual, replay); actions.addClassName("ge-actions");
        Div heroCopy = new Div(eyebrow, greeting, intro, actions);
        heroCopy.addClassName("ge-v2-hero-copy");
        Div stamp = new Div(new Span("G / E"), new Span("EXPLORE BEYOND"), new Span("PLAN  /  PACK  /  GO"));
        stamp.addClassName("ge-v2-stamp");
        stamp.getElement().setAttribute("aria-hidden", "true");
        hero.add(heroCopy, stamp);
        hero.addClassName("ge-v2-hero");
        Div quick = new Div(
            shortcut("01", "Travel calendar", "Find your next departure", () -> UI.getCurrent().navigate(TravelCalendarView.class)),
            shortcut("02", "Budget studio", "Make every rupiah count", () -> UI.getCurrent().navigate(BudgetView.class)),
            shortcut("03", "Packing checklist", "Get ready for your trip", () -> UI.getCurrent().navigate(PackingView.class)));
        quick.addClassName("ge-v2-quick-grid");
        stats.addClassName("ge-stat-grid");
        countdown.addClassName("ge-calendar-next");
        search.setPlaceholder("Search destination..."); search.setLabel("Destination"); search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.LAZY); search.setWidthFull();
        filter.setItems(TravelStyleFilter.values()); filter.setItemLabelGenerator(TravelStyleFilter::getLabel); filter.setValue(TravelStyleFilter.ALL);
        sort.setItems(TripSortOption.values()); sort.setItemLabelGenerator(TripSortOption::getLabel); sort.setValue(TripSortOption.NEWEST_FIRST);
        filter.setWidthFull(); sort.setWidthFull();
        search.addValueChangeListener(e -> refresh()); filter.addValueChangeListener(e -> refresh()); sort.addValueChangeListener(e -> refresh());
        viewToggle.addClickListener(e -> {tableMode = !tableMode; viewToggle.setText(tableMode ? "Card view" : "Table view"); refresh();});
        Div controls = new Div(search, filter, sort, viewToggle); controls.addClassName("ge-trip-controls");
        H2 title = new H2("My journeys"); title.addClassName("ge-card-title");
        statusFilters.addClassName("ge-v2-filters");
        for (String label : List.of("All", "Upcoming", "Ongoing", "Completed")) {
            Button chip = new Button(label, e -> { selectedStatus = label; syncStatus(); refresh(); });
            chip.addClassName("ge-v2-chip"); statusButtons.put(label, chip); statusFilters.add(chip);
        }
        syncStatus();
        Button reset = new Button("Reset filters", e -> {
            selectedStatus = "All"; syncStatus(); search.clear(); filter.setValue(TravelStyleFilter.ALL);
            sort.setValue(TripSortOption.NEWEST_FIRST); refresh();
        });
        reset.addClassName("ge-v2-reset"); statusFilters.add(reset);
        count.addClassName("ge-muted-text"); content.setWidthFull();
        add(hero, stats, countdown, quick, title, statusFilters, controls, count, content);
    }
    private Div shortcut(String number, String label, String subtitle, Runnable action) {
        Span index = new Span(number); index.addClassName("ge-v2-index");
        Button button = new Button(label, e -> action.run()); button.addClassName("ge-v2-shortcut");
        Paragraph note = new Paragraph(subtitle); note.addClassName("ge-v2-shortcut-note");
        Div copy = new Div(button, note); copy.addClassName("ge-v2-shortcut-copy");
        Div inner = new Div(index, copy); inner.addClassName("ge-v2-shortcut-inner"); return inner;
    }
    private void syncStatus() {
        statusButtons.forEach((label, button) -> {
            boolean active = label.equals(selectedStatus);
            button.getElement().setAttribute("aria-pressed", Boolean.toString(active));
            if (active) button.addClassName("ge-v2-chip-active"); else button.removeClassName("ge-v2-chip-active");
        });
    }
    @Override public void beforeEnter(BeforeEnterEvent event) {
        try {
            var user = auth.currentUser();
            if (user.isEmpty()) {event.forwardTo(LoginView.class); return;}
            greeting.setText("Ready to explore, " + user.get().fullName() + "?"); ready = true; refresh();
        } catch (DomainException e) {event.forwardTo(LoginView.class);}
    }
    private void refresh() {
        if (!ready) return;
        try {
            Long id = auth.requireUserId(); TripSummary s = trips.summary(id);
            stats.removeAll(); stats.add(stat("TOTAL JOURNEYS", ""+s.totalTrips()), stat("UPCOMING", ""+s.upcomingTrips()),
                stat("ONGOING", ""+s.ongoingTrips()), stat("COMPLETED", ""+s.completedTrips()), stat("ESTIMATED BUDGET", presenter.formatBudget(s.totalEstimatedBudget())));
            countdown.removeAll();
            LocalDate today = LocalDate.now(ZoneId.of("Asia/Jakarta"));
            var next = org.delcom.ifs25048springboottravelplanner.adapter.presenter.CalendarPresenter.nextTrip(trips.list(id, "", TravelStyleFilter.ALL, TripSortOption.DEPARTURE_ASC), today);
            countdown.setVisible(next.isPresent());
            next.ifPresent(t -> {
                Span label = new Span("NEXT ESCAPE"); label.addClassName("ge-hero-eyebrow");
                countdown.add(label, new H2(org.delcom.ifs25048springboottravelplanner.adapter.presenter.CalendarPresenter.daysUntil(today, t.startDate()) + " hari lagi"), new Paragraph(t.destination() + " / " + presenter.formatDate(t.startDate())), new Button("Travel calendar", e -> UI.getCurrent().navigate(TravelCalendarView.class)));
            });
            List<Trip> list = trips.list(id, search.getValue(), filter.getValue(), sort.getValue());
            if (!selectedStatus.equals("All")) {
                list = list.stream().filter(t -> selectedStatus.equals(presenter.status(t, today))).toList();
            }
            count.setText(list.size() + (list.size() == 1 ? " journey shown" : " journeys shown")); content.removeAll();
            if (list.isEmpty()) {
                Div empty = new Div(new H3("Your next adventure awaits"), new Paragraph("No matching journeys. Create a new trip or try a different filter."));
                empty.addClassName("ge-empty");
                empty.add(primary("Plan a journey", () -> edit(null)));
                content.add(empty);
            } else if (tableMode) showGrid(list);
            else {Div cards = new Div(); cards.addClassName("ge-journey-grid"); for (Trip t : list) cards.add(card(t)); content.add(cards);}
        } catch (DomainException e) {Notification.show(e.getMessage());}
    }
    private Div stat(String title, String value) {
        Span label = new Span(title); label.addClassName("ge-stat-label");
        H3 number = new H3(value); number.addClassName("ge-stat-value");
        Div box = new Div(label, number); box.addClassName("ge-stat"); return box;
    }
    private Div card(Trip t) {
        Div banner = new Div(); banner.addClassNames("ge-trip-banner", "ge-style-" + t.style().name().toLowerCase(java.util.Locale.ROOT));
        Span badge = new Span(presenter.status(t, LocalDate.now(ZoneId.of("Asia/Jakarta")))); badge.addClassName("ge-trip-status");
        H3 title = new H3(t.destination()); title.addClassName("ge-trip-name");
        banner.add(badge, title);
        if (t.coverPath() != null) {
            try {
                String url = images.cover(auth.requireUserId(),t.id());
                if(url != null) {
                    Image photo = new Image(url,"Cover of "+t.destination()); photo.addClassName("ge-cover-image");
                    photo.getElement().setAttribute("loading", "lazy");
                    banner.addComponentAsFirst(photo); banner.addClassName("ge-has-cover");
                    Button preview = new Button("View photo",e -> preview(t.id())); preview.addClassName("ge-cover-preview"); banner.add(preview);
                }
            } catch (DomainException ex) { /* fallback gradient if image is missing */ }
        }
        Div body = new Div(); body.addClassName("ge-trip-card-body");
        Span meta = new Span(presenter.formatStyle(t.style())+" / "+presenter.formatDuration(t)); meta.addClassName("ge-stat-label");
        Paragraph description = new Paragraph(t.summary()); description.addClassName("ge-trip-snippet");
        H3 price = new H3(presenter.formatBudget(t.estimatedBudget())); price.addClassName("ge-card-title");
        body.add(meta, new Span(presenter.formatDateRange(t)), description, price, buttons(t));
        Div card = new Div(banner, body); card.addClassName("ge-journey-card"); return card;
    }
    private Div buttons(Trip t) {
        Button detail = new Button("Details", e -> details(t.id()));
        Button edit = new Button("Edit", e -> edit(t.id()));
        Button delete = new Button("Delete", e -> confirmDelete(t.id())); delete.addClassName("ge-danger");
        Button cover = new Button("Cover photo",e -> manageCover(t.id()));
        Div row = new Div(detail, edit, cover, delete); row.addClassName("ge-actions"); return row;
    }
    private void manageCover(Long id) {
        try {
            Trip t = trips.find(auth.requireUserId(),id);
            new ImageUploadDialog("Cover photo - "+t.destination(),t.coverPath()!=null,
                (name,data) -> images.replaceCover(auth.requireUserId(),id,name,data),
                () -> images.removeCover(auth.requireUserId(),id),this::refresh).open();
        } catch(DomainException ex) {Notification.show(ex.getMessage());}
    }
    private void preview(Long id) {
        try {
            Long actor=auth.requireUserId(); Trip t=trips.find(actor,id); String url=images.cover(actor,id);
            if(url!=null) new ImagePreviewDialog(t.destination(),url).open();
        } catch(DomainException ex) {Notification.show(ex.getMessage());}
    }
    private void showGrid(List<Trip> list) {
        Grid<Trip> grid = new Grid<>(); grid.setItems(list); grid.setWidthFull();
        grid.addColumn(Trip::destination).setHeader("Destination").setAutoWidth(true);
        grid.addColumn(presenter::formatDateRange).setHeader("Dates").setAutoWidth(true);
        grid.addColumn(t -> presenter.formatStyle(t.style())).setHeader("Style").setAutoWidth(true);
        grid.addColumn(t -> presenter.formatBudget(t.estimatedBudget())).setHeader("Budget").setAutoWidth(true);
        grid.addComponentColumn(this::buttons).setHeader("Actions").setAutoWidth(true).setFlexGrow(0);
        grid.setHeight("480px"); content.add(grid);
    }
    private void edit(Long id) {
        try {
            Long actor = auth.requireUserId(); Trip original = id == null ? null : trips.find(actor,id);
            new TripFormDialog(auth, trips, original, null, this::refresh).open();
        } catch (DomainException e) {Notification.show(e.getMessage());}
    }
    private void details(Long id) {
        try {
            Trip t = trips.find(auth.requireUserId(), id);
            Dialog d = new Dialog(); d.setHeaderTitle(t.destination()); d.setWidth("min(760px, 94vw)");
            VerticalLayout box = new VerticalLayout(); box.setPadding(false);
            if(t.coverPath()!=null) {
                try {String url=images.cover(auth.requireUserId(),id); if(url!=null) {Image img=new Image(url,t.destination()); img.addClassName("ge-detail-photo"); box.add(img,new Button("Zoom photo",e -> preview(id)));}}
                catch(DomainException ex) { /* remaining details still available */ }
            }
            box.add(new Span(presenter.formatDateRange(t)+" / "+presenter.formatBudget(t.estimatedBudget())));
            section(box,"Overview",t.summary()); timeline(box,t.itinerary()); section(box,"Packing list",t.packingList()); section(box,"Travel tips",t.tips());
            d.add(box); d.getFooter().add(new Button("Close",e -> d.close())); d.open();
        } catch (DomainException e) {Notification.show(e.getMessage());}
    }
    private void timeline(VerticalLayout box, String itinerary) {
        box.add(new H3("Day-by-day itinerary"));
        Div timeline = new Div(); timeline.addClassName("ge-v2-timeline");
        // Preserve the user's wording and continuation lines; no AI call or data change.
        String[] parts = itinerary.split("(?m)(?=^\\s*Hari\\s+\\d+\\s*:)");
        for (String part : parts) {
            if (part.isBlank()) continue;
            Paragraph text = new Paragraph(part.strip()); text.addClassName("ge-v2-timeline-text");
            Div item = new Div(text); item.addClassName("ge-v2-timeline-item"); timeline.add(item);
        }
        box.add(timeline);
    }
    private void section(VerticalLayout box,String title,String value) {
        Paragraph p = new Paragraph(value); p.getStyle().set("white-space","pre-wrap"); box.add(new H3(title),p);
    }
    private void confirmDelete(Long id) {
        try {
            Trip t = trips.find(auth.requireUserId(),id);
            Dialog d = new Dialog(); d.setHeaderTitle("Delete journey?"); d.add(new Paragraph("Delete "+t.destination()+"? This cannot be undone."));
            Button remove = new Button("Delete", e -> {
                try {images.deleteTrip(auth.requireUserId(),id); d.close(); refresh(); Notification.show("Journey deleted.");}
                catch (DomainException ex) {Notification.show(ex.getMessage());}
            }); remove.addClassName("ge-danger"); d.getFooter().add(new Button("Cancel", e -> d.close()),remove); d.open();
        } catch (DomainException e) {Notification.show(e.getMessage());}
    }
    static Button primary(String label,Runnable action) {
        Button b = new Button(label,e -> action.run()); b.addThemeVariants(ButtonVariant.LUMO_PRIMARY); b.addClassName("ge-primary-button"); return b;
    }
}
