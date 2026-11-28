package org.delcom.ifs25048springboottravelplanner.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.shared.Registration;
import org.delcom.ifs25048springboottravelplanner.domain.entity.AiGeneratedTrip;
import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import org.delcom.ifs25048springboottravelplanner.framework.auth.AuthSession;
import org.delcom.ifs25048springboottravelplanner.usecase.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;

public class TripAiDialog extends Dialog {
    private CompletableFuture<AiGeneratedTrip> pending;
    private Registration poll;
    private UI owner;
    private int previousInterval;
    private final TextArea prompt = new TextArea("Describe your dream trip");
    private final ProgressBar progress = new ProgressBar();
    private final Paragraph status = new Paragraph();
    private final Button generate;
    public TripAiDialog(AuthSession auth, TripAiUseCase ai, TripUseCase trips, Executor executor, Runnable onSaved) {
        setHeaderTitle("Your AI travel companion"); setWidth("min(650px, 94vw)"); setCloseOnOutsideClick(false);
        prompt.setWidthFull(); prompt.setMinHeight("150px"); prompt.setMaxLength(TripAiUseCase.MAX_PROMPT_LENGTH);
        String example = "Buat itinerary 3 hari ke Danau Toba mulai 10 Januari 2027, gaya hemat, anggaran Rp2500000. Sertakan packing list dan tips perjalanan.";
        prompt.setPlaceholder(example);
        Button sample = new Button("Use example prompt",e -> prompt.setValue(example));
        progress.setIndeterminate(true); progress.setVisible(false); status.addClassName("ge-muted-text");
        generate = TripView.primary("Generate itinerary", () -> {});
        generate.addClickListener(e -> {
            if(pending != null || prompt.getValue().isBlank()) {if(pending == null) status.setText("Please enter a travel prompt."); return;}
            try {
                Long actor = auth.requireUserId(); String request = prompt.getValue(); owner = UI.getCurrent();
                previousInterval = owner.getPollInterval(); generate.setEnabled(false); sample.setEnabled(false); prompt.setReadOnly(true); progress.setVisible(true); status.setText("Creating your itinerary...");
                pending = CompletableFuture.supplyAsync(() -> {
                    try {return ai.generate(actor,request);} catch (DomainException ex) {throw new CompletionException(ex);}
                }, executor);
                poll = owner.addPollListener(event -> {
                    if(pending == null || !pending.isDone()) return;
                    try {
                        if(!actor.equals(auth.requireUserId()) || !isOpened()) {close(); return;}
                        AiGeneratedTrip draft = pending.join(); stop(); close();
                        new TripFormDialog(auth,trips,null,draft,onSaved).open();
                    } catch (CompletionException ex) {
                        stop(); status.setText("AI generation failed. Check API configuration or try again. You can also create a trip manually."); sample.setEnabled(true);
                    } catch (DomainException ex) {stop(); close();}
                });
                owner.setPollInterval(750);
            } catch (DomainException | RuntimeException ex) {stop(); status.setText("Unable to start AI generation. Please try again."); sample.setEnabled(true);}
        });
        add(new Paragraph("Tell us your destination, dates, travel style and budget. Review the generated draft before saving."), prompt,sample,progress,status);
        getFooter().add(new Button("Cancel",e -> close()),generate);
        addOpenedChangeListener(e -> {if(!e.isOpened()) stop();});
        addDetachListener(e -> stop());
    }
    private void stop() {
        if(pending != null) {pending.cancel(true); pending = null;}
        if(poll != null) {poll.remove(); poll = null;}
        if(owner != null) {owner.setPollInterval(previousInterval); owner = null;}
        generate.setEnabled(true); prompt.setReadOnly(false); progress.setVisible(false);
    }
}
