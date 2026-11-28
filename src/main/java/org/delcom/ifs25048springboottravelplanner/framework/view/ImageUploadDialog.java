package org.delcom.ifs25048springboottravelplanner.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25048springboottravelplanner.adapter.storage.FileStorage;
import org.delcom.ifs25048springboottravelplanner.domain.exception.DomainException;
import java.io.IOException;

public final class ImageUploadDialog extends Dialog {
    @FunctionalInterface public interface SaveImage { void save(String name,byte[] data) throws DomainException; }
    @FunctionalInterface public interface RemoveImage { void remove() throws DomainException; }
    private record Pending(String name,byte[] data) {}
    private Pending pending;
    public ImageUploadDialog(String title, boolean hasImage, SaveImage action, RemoveImage remove, Runnable refreshed) {
        setHeaderTitle(title); setWidth("min(540px, 94vw)"); setCloseOnOutsideClick(false);
        Paragraph hint = new Paragraph("Choose a JPEG or PNG image, up to 2 MB. Then select Save photo.");
        Paragraph status = new Paragraph(); status.addClassName("ge-muted-text");
        Button save = TripView.primary("Save photo", () -> {}); save.setEnabled(false);
        UI owner = UI.getCurrent();
        UploadHandler handler = event -> {
            byte[] bytes;
            try (var in = event.getInputStream()) { bytes = in.readNBytes(FileStorage.MAX_BYTES+1); }
            if (bytes.length == 0 || bytes.length > FileStorage.MAX_BYTES) throw new IOException("Image must be between 1 byte and 2 MB.");
            String name = event.getFileName();
            owner.access(() -> {
                if (!isOpened()) return;
                pending = new Pending(name,bytes); status.setText("Ready to save: "+name); save.setEnabled(true);
            });
        };
        Upload upload = new Upload(handler); upload.setMaxFiles(1); upload.setMaxFileSize(FileStorage.MAX_BYTES);
        upload.setAcceptedFileTypes("image/jpeg","image/png",".jpg",".jpeg",".png"); upload.setWidthFull();
        upload.addFileRejectedListener(e -> {pending=null; save.setEnabled(false); status.setText(e.getErrorMessage());});
        upload.addFailedListener(e -> {pending=null; save.setEnabled(false); status.setText("Upload failed. Try a JPEG or PNG up to 2 MB.");});
        save.addClickListener(e -> {
            if (pending == null) return;
            try { action.save(pending.name(),pending.data()); pending=null; close(); refreshed.run(); }
            catch (DomainException ex) { status.setText(ex.getMessage()); }
        });
        add(hint,upload,status);
        if(hasImage) {
            Button delete = new Button("Remove photo", e -> {
                Dialog confirm = new Dialog(); confirm.setHeaderTitle("Remove this photo?");
                confirm.add(new Paragraph("Your other information will not change."));
                confirm.getFooter().add(new Button("Cancel",x -> confirm.close()),new Button("Remove",x -> {
                    try {remove.remove(); pending=null; confirm.close(); close(); refreshed.run();}
                    catch (DomainException ex) {status.setText(ex.getMessage()); confirm.close();}
                })); confirm.open();
            }); delete.addClassName("ge-danger"); getFooter().add(delete);
        }
        getFooter().add(new Button("Cancel",e -> {pending=null; close();}),save);
        addOpenedChangeListener(e -> {if (!e.isOpened()) pending=null;});
    }
}
