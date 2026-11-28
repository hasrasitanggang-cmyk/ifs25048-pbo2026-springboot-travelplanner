package org.delcom.ifs25048springboottravelplanner.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;

public final class ImagePreviewDialog extends Dialog {
    private int zoom = 100;
    public ImagePreviewDialog(String title,String url) {
        setHeaderTitle(title); setWidth("min(960px, 95vw)");
        Image image = new Image(url,title); image.setWidth("100%");
        image.getStyle().set("display","block").set("height","auto");
        Div viewport = new Div(image); viewport.addClassName("ge-image-viewport");
        Span value = new Span("100%");
        Button minus = new Button("-",e -> {zoom=Math.max(50,zoom-25); image.setWidth(zoom+"%"); value.setText(zoom+"%");});
        Button plus = new Button("+",e -> {zoom=Math.min(250,zoom+25); image.setWidth(zoom+"%"); value.setText(zoom+"%");});
        Button reset = new Button("Reset",e -> {zoom=100; image.setWidth("100%"); value.setText("100%");});
        add(viewport); getFooter().add(minus,value,plus,reset,new Button("Close",e -> close()));
    }
}
