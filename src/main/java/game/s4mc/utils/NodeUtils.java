package game.s4mc.utils;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Tooltip;
import javafx.scene.paint.Color;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;

public class NodeUtils {

    public static Button createIconButton(Ikon icon, String tooltipText) {
        return createIconButton(icon, new SimpleStringProperty(tooltipText));
    }

    public static Button createIconButton(Ikon icon, StringProperty tooltipTextProperty) {
        Button button = new Button();
        button.setPrefHeight(42);
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.setGraphic(NodeUtils.createFontIcon(icon, 26));

        Tooltip tooltip = new Tooltip();
        tooltip.textProperty().bind(tooltipTextProperty);
        button.setTooltip(tooltip);

        return button;
    }

    public static FontIcon createFontIcon(Ikon ikon, int iconSize) {
        FontIcon fontIcon = new FontIcon(ikon);
        fontIcon.setIconColor(Color.WHITE);
        fontIcon.setIconSize(iconSize);
        return fontIcon;
    }
}
