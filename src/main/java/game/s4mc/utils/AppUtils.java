package game.s4mc.utils;

import java.util.Locale;

public class AppUtils {

    public static String getSystemLanguageName() {
        return switch (Locale.getDefault().getLanguage()) {
            case "ru" -> "Русский";
            case "uk" -> "Українська";
            case "ko" -> "한국어";
            default -> "English";
        };
    }

    public static String getLanguageCodeFromName(String languageName) {
        return switch (languageName) {
            case "Русский" -> "ru";
            case "Українська" -> "uk";
            case "한국어" -> "ko";
            default -> "en";
        };
    }
}
