package org.delcom.ifs25048springboottravelplanner.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.textfield.*;
import org.delcom.ifs25048springboottravelplanner.domain.entity.*;
import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import org.delcom.ifs25048springboottravelplanner.framework.auth.AuthSession;
import org.delcom.ifs25048springboottravelplanner.usecase.TripUseCase;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;

public class TripFormDialog extends Dialog {
    private final TextField destination = new TextField("Destination");
    private final DatePicker start = new DatePicker("Start date"), end = new DatePicker("End date");
    private final ComboBox<TravelStyle> style = new ComboBox<>("Travel style");
    private final TextField budget = new TextField("Estimated budget (IDR)");
    private final TextArea summary = area("Summary",20000), itinerary = area("Itinerary",60000), packing = area("Packing list",20000), tips = area("Travel tips",20000);
    private final Paragraph error = new Paragraph();
    public TripFormDialog(AuthSession auth, TripUseCase trips, Trip original, AiGeneratedTrip draft, Runnable onSaved) {
        setHeaderTitle(original != null ? "Edit journey" : draft != null ? "Review AI itinerary" : "Create a journey");
        setWidth("min(780px, 95vw)"); setCloseOnOutsideClick(false);
        destination.setMaxLength(200); destination.setWidthFull(); budget.setWidthFull(); budget.setPlaceholder("2500000");
        style.setItems(TravelStyle.values()); style.setItemLabelGenerator(TravelStyle::getLabel); style.setWidthFull();
        start.setWidthFull(); end.setWidthFull();
        itinerary.setPlaceholder("Hari 1: Arrival and sightseeing\nHari 2: Explore the city");
        Div pair = new Div(start,end,style,budget); pair.addClassName("ge-form-grid");
        Div form = new Div(destination,pair,summary,itinerary,packing,tips,error); form.addClassName("ge-trip-form");
        error.addClassName("ge-danger"); error.setVisible(false);
        if (original != null) fill(new AiGeneratedTrip(original.destination(),original.startDate(),original.endDate(),original.style(),original.summary(),original.itinerary(),original.estimatedBudget(),original.packingList(),original.tips()));
        else if (draft != null) fill(draft);
        else {LocalDate date = LocalDate.now(ZoneId.of("Asia/Jakarta")).plusDays(1); start.setValue(date); end.setValue(date); style.setValue(TravelStyle.RELAXED);}
        Paragraph note = new Paragraph(draft == null ? "Use whole Rupiah values and one Hari N: entry per day." : "AI estimates are suggestions, not live prices. Review dates, itinerary and budget before saving."); note.addClassName("ge-muted-text");
        add(note,form);
        Button save = TripView.primary("Save journey", () -> {});
        save.addClickListener(e -> {
            save.setEnabled(false); error.setVisible(false);
            try {
                BigDecimal amount = new BigDecimal(budget.getValue().trim());
                Long actor = auth.requireUserId();
                Trip data = new Trip(null,actor,destination.getValue(),start.getValue(),end.getValue(),style.getValue(),summary.getValue(),itinerary.getValue(),amount,packing.getValue(),tips.getValue(),original == null ? null : trips.find(actor,original.id()).coverPath(),null,null);
                if(original == null) trips.create(actor,data); else trips.update(actor,original.id(),data);
                close(); onSaved.run();
                com.vaadin.flow.component.notification.Notification.show("Journey saved.");
            } catch (NumberFormatException ex) {showError("Enter a valid whole Rupiah budget, for example 2500000.");}
            catch (DomainException ex) {showError(ex.getMessage());}
            finally {save.setEnabled(true);}
        });
        getFooter().add(new Button("Cancel",e -> close()),save);
    }
    private static TextArea area(String title,int max) {TextArea a = new TextArea(title); a.setWidthFull(); a.setMaxLength(max); a.setMinHeight("100px"); return a;}
    private void showError(String message) {error.setText(message); error.setVisible(true);}
    private void fill(AiGeneratedTrip t) {
        destination.setValue(t.destination()); start.setValue(t.startDate()); end.setValue(t.endDate()); style.setValue(t.style());
        budget.setValue(t.estimatedBudget().toPlainString()); summary.setValue(t.summary()); itinerary.setValue(t.itinerary()); packing.setValue(t.packingList()); tips.setValue(t.tips());
    }
}
