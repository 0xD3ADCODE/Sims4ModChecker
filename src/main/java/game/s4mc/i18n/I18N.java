package game.s4mc.i18n;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import lombok.Getter;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.concurrent.ConcurrentHashMap;

public class I18N {
    @Getter
    private static ResourceBundle resourceBundle;

    private static final Map<String, StringProperty> i18nProperties = new ConcurrentHashMap<>();

    public static void load() {
        load(null);
    }

    public static void load(String langCode) {
        if (langCode != null && !langCode.isEmpty()) {
            setLocale(langCode);
        }

        resourceBundle = ResourceBundle.getBundle("i18n", Locale.getDefault());
        resourceBundle.keySet().forEach(key -> {
            Optional.ofNullable(i18nProperties.get(key))
                    .ifPresentOrElse(
                            property -> property.set(resourceBundle.getString(key)),
                            () -> i18nProperties.put(key, new SimpleStringProperty(resourceBundle.getString(key)))
                    );
        });
    }

    @SuppressWarnings("deprecation")
    public static void setLocale(String langCode) {
        if (langCode != null && !langCode.isEmpty()) {
            Locale.setDefault(new Locale(langCode));
        }
    }

    public static StringProperty getStringProperty(String key) {
        return getStringOrDefault(key, "no_string: " + key);
    }

    private static StringProperty getStringOrDefault(String key, String def) {
        try {
            StringProperty property = i18nProperties.get(key);
            if (property == null) {
                property = new SimpleStringProperty(def);
            }
            return property;
        } catch (Exception ex) {
            ex.printStackTrace();
            return new SimpleStringProperty(def);
        }
    }
}
