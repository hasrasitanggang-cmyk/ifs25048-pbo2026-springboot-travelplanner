package org.delcom.ifs25048springboottravelplanner.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.router.*;
import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import org.delcom.ifs25048springboottravelplanner.framework.auth.AuthSession;
import org.delcom.ifs25048springboottravelplanner.usecase.*;
import org.delcom.ifs25048springboottravelplanner.adapter.presenter.TripPresenter;
import java.util.*;

@Route(value="packing",layout=MainLayout.class)
@PageTitle("Packing checklist | Green Explorer")
@StyleSheet("context://green-explorer-motion-v3.css")
public class PackingView extends VerticalLayout implements BeforeEnterObserver {
    private final AuthSession auth;
    private final TripUseCase trips;
    private final PackingUseCase packing;
    private final ComboBox<Trip> selector=new ComboBox<>("Choose a journey");
    private final Div panel=new Div();
    private final TripPresenter presenter;
    private boolean ready;
    public PackingView(AuthSession auth,TripUseCase trips,PackingUseCase packing,TripPresenter presenter){
        this.auth=auth;this.trips=trips;this.packing=packing;this.presenter=presenter;
        addClassName("ge-trip-page");setWidthFull();setPadding(false);setSpacing(false);
        Div hero=new Div();hero.addClassName("ge-admin-hero");
        Span eyebrow=new Span("YOUR WORKSPACE / PACKING CHECKLIST");eyebrow.addClassName("ge-hero-eyebrow");
        hero.add(eyebrow,new H2("Pack light. Travel ready."),new Paragraph("Check off your essentials. Progress is saved automatically for each journey."));
        selector.setWidthFull();selector.setItemLabelGenerator(t->t.destination()+" / "+presenter.formatDateRange(t));
        selector.addValueChangeListener(e->{if(ready)render();});
        Button refresh=new Button("Refresh",e->loadTrips());
        Div controls=new Div(selector,refresh);controls.addClassName("ge-budget-controls");
        panel.addClassName("ge-admin-panel");add(hero,controls,panel);
    }
    @Override public void beforeEnter(BeforeEnterEvent event){
        try{if(auth.currentUser().isEmpty()){event.forwardTo(LoginView.class);return;}ready=true;loadTrips();}
        catch(DomainException e){event.forwardTo(LoginView.class);}
    }
    private void loadTrips(){
        try{
            Long selected=selector.getValue()==null?null:selector.getValue().id();
            List<Trip> own=trips.list(auth.requireUserId(),"",TravelStyleFilter.ALL,TripSortOption.NEWEST_FIRST);
            ready=false;selector.setItems(own);selector.clear();
            if(!own.isEmpty())selector.setValue(own.stream().filter(t->Objects.equals(t.id(),selected)).findFirst().orElse(own.get(0)));
            ready=true;render();
        }catch(DomainException e){ready=true;panel.removeAll();panel.add(new Paragraph("Unable to load journeys."));Notification.show(e.getMessage());}
    }
    private void render(){
        panel.removeAll();Trip trip=selector.getValue();
        if(trip==null){panel.add(new H3("No journeys yet"),new Paragraph("Create a journey to start your packing checklist."),new Button("Go to journeys",e->UI.getCurrent().navigate(TripView.class)));return;}
        try{show(trip.id(),packing.load(auth.requireUserId(),trip.id()));}
        catch(DomainException e){panel.add(new Paragraph("Unable to load checklist."));Notification.show(e.getMessage());}
    }
    private void show(Long id,PackingUseCase.Snapshot state){
        panel.removeAll();Trip selected=selector.getValue();if(selected==null||!Objects.equals(id,selected.id()))return;
        H3 title=new H3(selected.destination());Span progressLabel=new Span();progressLabel.addClassName("ge-packing-count");
        ProgressBar progress=new ProgressBar();progress.setMin(0);progress.setMax(1);progress.setWidthFull();progress.addClassName("ge-packing-progress");
        updateProgress(state,progress,progressLabel);
        Div head=new Div(title,progressLabel);head.addClassName("ge-packing-head");panel.add(head,progress);
        if(state.items().isEmpty())panel.add(new Paragraph("No packing items. Edit the journey to add one item per line."));
        Div list=new Div();list.addClassName("ge-packing-list");
        for(int i=0;i<state.total();i++){
            int index=i;Checkbox check=new Checkbox(state.items().get(i));check.setValue(state.checked().contains(i));
            check.addClassName("ge-packing-item");
            check.addValueChangeListener(e->{if(!e.isFromClient())return;try{
                PackingUseCase.Snapshot updated=packing.setChecked(auth.requireUserId(),id,state.revision(),index,e.getValue());
                updateProgress(updated,progress,progressLabel);
            }catch(DomainException ex){Notification.show(ex.getMessage());render();}});
            list.add(check);
        }
        Button reset=new Button("Reset checklist",e->{try{show(id,packing.reset(auth.requireUserId(),id,state.revision()));}catch(DomainException ex){Notification.show(ex.getMessage());render();}});
        reset.setEnabled(state.total()>0);panel.add(list,reset,new Paragraph("One item per line in the journey packing list. Editing the list starts a new checklist version."));
    }
    private void updateProgress(PackingUseCase.Snapshot s,ProgressBar progress,Span label){
        progress.setValue(s.fraction());label.setText(s.done()+" / "+s.total()+" packed - "+Math.round(s.fraction()*100)+"%");
        progress.getElement().setAttribute("aria-label",label.getText());
    }
}
