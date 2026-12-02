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
    private final com.vaadin.flow.component.html.Div steps = new com.vaadin.flow.component.html.Div(
        new com.vaadin.flow.component.html.Span("01  Describe"),
        new com.vaadin.flow.component.html.Span("02  Generate"),
        new com.vaadin.flow.component.html.Span("03  Review & save"));
    private final java.util.List<Button> presets = new java.util.ArrayList<>();
    public TripAiDialog(AuthSession auth, TripAiUseCase ai, TripUseCase trips, Executor executor, Runnable onSaved) {
        setHeaderTitle("Your AI travel companion"); setWidth("min(650px, 94vw)"); setCloseOnOutsideClick(false);
        prompt.setWidthFull(); prompt.setMinHeight("150px"); prompt.setMaxLength(TripAiUseCase.MAX_PROMPT_LENGTH);
        java.time.LocalDate start = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Jakarta")).plusDays(30);
        String example = "Buat itinerary 3 hari ke Danau Toba mulai " + start + ", gaya hemat, anggaran Rp2500000. Sertakan packing list dan tips perjalanan.";
        prompt.setPlaceholder(example);
        Button sample = new Button("Danau Toba / Hemat",e -> prompt.setValue(example));
        Button bali = new Button("Bali / Santai",e -> prompt.setValue("Buat itinerary 5 hari ke Bali mulai " + start + ", gaya santai, anggaran Rp5000000. Sertakan packing list dan tips perjalanan."));
        Button adventure = new Button("Adventure",e -> prompt.setValue("Buat itinerary 4 hari ke Lombok mulai " + start + ", gaya petualangan, anggaran Rp4000000. Sertakan packing list dan tips perjalanan."));
        presets.addAll(java.util.List.of(sample,bali,adventure));
        com.vaadin.flow.component.html.Div choices = new com.vaadin.flow.component.html.Div(sample,bali,adventure);
        choices.addClassName("ge-v2-prompt-presets");
        presets.forEach(b -> b.addClassName("ge-v2-chip"));
        progress.setIndeterminate(true); progress.setVisible(false); progress.addClassName("ge-motion-progress"); status.addClassName("ge-muted-text"); status.addClassName("ge-ai-status");
        status.getElement().setAttribute("role", "status");
        status.getElement().setAttribute("aria-live", "polite");
        generate = TripView.primary("Generate itinerary", () -> {});
        generate.addClickListener(e -> {
            if(pending != null || prompt.getValue().isBlank()) {if(pending == null) status.setText("Please enter a travel prompt."); return;}
            try {
                Long actor = auth.requireUserId(); String request = prompt.getValue(); owner = UI.getCurrent();
                previousInterval = owner.getPollInterval(); generate.setEnabled(false); presets.forEach(b -> b.setEnabled(false)); prompt.setReadOnly(true); progress.setVisible(true); steps.addClassName("ge-ai-running"); status.setText("Creating your itinerary...");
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
        steps.addClassName("ge-v2-ai-steps");
        add(steps, new Paragraph("Choose an inspiration below or describe your own destination, dates, travel style and budget. Review the generated draft before saving."), choices, prompt,progress,status);
        getFooter().add(new Button("Cancel",e -> close()),generate);
        addOpenedChangeListener(e -> {if(!e.isOpened()) stop();});
        addDetachListener(e -> stop());
    }
    private void stop() {
        if(pending != null) {pending.cancel(true); pending = null;}
        if(poll != null) {poll.remove(); poll = null;}
        if(owner != null) {owner.setPollInterval(previousInterval); owner = null;}
        generate.setEnabled(true); presets.forEach(b -> b.setEnabled(true)); prompt.setReadOnly(false); progress.setVisible(false); steps.removeClassName("ge-ai-running");
    }
}
