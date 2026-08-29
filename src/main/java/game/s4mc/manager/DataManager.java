package game.s4mc.manager;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import game.s4mc.model.Mod;
import game.s4mc.service.enums.Strategy;
import game.s4mc.service.model.Rule;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import lombok.Getter;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DataManager {
    private static final Logger LOG = Logger.getLogger(DataManager.class.getName());
    private static DataManager instance;

    private static final Path DATA_DIR = Paths.get(System.getProperty("user.home"), ".sims4modchecker");
    private static final String MODS_FILE = DATA_DIR.resolve("mods.json").toString();
    private static final String RULES_FILE = DATA_DIR.resolve("rules.json").toString();
    private static final String COVERS_DIR = DATA_DIR.resolve("covers").toString();
    private final ObjectMapper mapper = new ObjectMapper();

    @Getter
    private final ObservableList<Mod> modList = FXCollections.observableArrayList();
    @Getter
    private final ObservableList<Rule> rulesList = FXCollections.observableArrayList();

    public static DataManager getInstance() {
        if (instance == null) {
            instance = new DataManager();
        }
        return instance;
    }

    private DataManager() {
        createDirs();
        migrateLegacyFiles();
    }

    private void createDirs() {
        try {
            Files.createDirectories(DATA_DIR);
            Files.createDirectories(Paths.get(COVERS_DIR));
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Failed to create data directories", e);
        }
    }

    private void migrateLegacyFiles() {
        migrateSingleFile("mods.json", MODS_FILE);
        migrateSingleFile("rules.json", RULES_FILE);
    }

    private void migrateSingleFile(String legacyName, String newPath) {
        File legacy = new File(legacyName);
        File target = new File(newPath);
        if (legacy.exists() && !target.exists()) {
            try {
                Files.move(legacy.toPath(), target.toPath());
                LOG.info("Migrated " + legacyName + " to " + newPath);
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Failed to migrate " + legacyName, e);
            }
        }
    }

    public void save() {
        try {
            mapper.writerWithDefaultPrettyPrinter().writeValue(new File(MODS_FILE), modList);
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Failed to save mods.json", e);
        }
    }

    public void load() {
        modList.addAll(loadJson(MODS_FILE, mapper.getTypeFactory().constructCollectionType(List.class, Mod.class)));
        reloadRules();
    }

    public void reloadRules() {
        rulesList.clear();

        rulesList.addAll(
                // --- Synthira (original) ---
                new Rule("019b4232-629f-7994-9bfa-ab02357b5005", "Synthira", "Itemprop->Version", Strategy.CSS_TEXT, "[itemprop=version]"),
                new Rule("019b4232-7e56-7f5d-9c74-e13c51a42a5d", "Synthira", "Версия файла", Strategy.REGEX_HTML, "Версия файла:\\s*<[^>]+>([^<]+)"),
                new Rule("019b4232-8e16-797e-9fb9-f05a9e2a4811", "Synthira", "Дата обновления", Strategy.REGEX_TEXT, "Обновлено:\\s*(\\d{2}\\.\\d{2}\\.\\d{4}(?:,\\s*\\d{2}:\\d{2})?)"),
                new Rule("019b4232-b0ee-7cb6-9bc6-27f938ba8c55", "Synthira", "Обновлена версия", Strategy.REGEX_TEXT, "Обновлена версия\\s+([0-9a-zA-Z\\./]+)"),

                // --- MCCC (deaderpool-mccc.com) ---
                new Rule("a1000001-mccc-0001-0001-000000000001", "MCCC", "MCCC Download Page Version", Strategy.REGEX_TEXT, "MC Command Center\\s+(\\d{4}\\.\\d+\\.\\d+)"),

                // --- WickedWhims (wickedwhimsmod.com / itch.io) ---
                new Rule("a1000002-wwms-0001-0001-000000000001", "WickedWhims", "WickedWhims Version", Strategy.REGEX_TEXT, "WickedWhims\\s+(v\\d+[a-z]*)"),
                new Rule("a1000002-wwms-0001-0002-000000000001", "WickedWhims", "WickedWhims itch.io", Strategy.REGEX_TEXT, "WickedWhims\\s+(v\\d+[a-z]*)\\s*-\\s*PUBLIC"),

                // --- Basemental (basementalcc.com) ---
                new Rule("a1000003-bsmn-0001-0001-000000000001", "Basemental", "Basemental Version", Strategy.REGEX_TEXT, "(\\d+\\.\\d+\\.\\d+)\\s*\\(PUBLIC\\)"),

                // --- NisaK Wicked Perversions (wicked.cc) ---
                new Rule("a1000004-nisa-0001-0001-000000000001", "NisaK", "Wicked Perversions Version", Strategy.REGEX_TEXT, "Current Version:\\s*([\\w.]+)"),
                new Rule("a1000004-nisa-0001-0002-000000000001", "NisaK", "WP Download File", Strategy.REGEX_TEXT, "NisaWickedPerversionsvLL[_.]([\\d_]+(?:[a-z])?)\\.zip"),

                // --- Lumpinou (lumpinoumods.com / patreon) ---
                new Rule("a1000005-lump-0001-0001-000000000001", "Lumpinou", "RPO Collection Version", Strategy.REGEX_TEXT, "RPO\\s+Collection\\s+v([\\d.]+)"),
                new Rule("a1000005-lump-0001-0002-000000000001", "Lumpinou", "Lumpinou Patreon Version", Strategy.REGEX_TEXT, "(?:v|version\\s+)([\\d.]+)\\s*(?:\\(|\\[|-)"),

                // --- SimRealist (itch.io) ---
                new Rule("a1000006-simr-0001-0001-000000000001", "SimRealist", "SimRealist itch.io", Strategy.REGEX_TEXT, "SimRealist[_\\s]+[-_\\w]+[_\\s]+(\\d+\\.\\d+\\.\\d+\\.\\d+)\\.zip"),
                new Rule("a1000006-simr-0001-0002-000000000001", "SimRealist", "SimRealist Page Version", Strategy.REGEX_TEXT, "Version\\s+(\\d+\\.\\d+\\.\\d+(?:\\.\\d+)?)"),

                // --- Generic (last resort) ---
                new Rule("019b4232-c111-75b5-8b44-54943df3509f", "Generic", "vX.X.X", Strategy.REGEX_TEXT, "v?(\\d+\\.\\d+(?:\\.\\d+)?)")
        );

        rulesList.addAll(loadJson(RULES_FILE, mapper.getTypeFactory().constructCollectionType(List.class, Rule.class)));
    }

    private <T> List<T> loadJson(String fileName, JavaType javaType) {
        File file = new File(fileName);
        if (!file.exists()) {
            return new ArrayList<>();
        }
        try {
            return mapper.readValue(file, javaType);
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Failed to load " + fileName, e);
        }
        return new ArrayList<>();
    }

    public void add(Mod mod) {
        modList.add(mod);
        save();
    }

    public void remove(Mod mod) {
        modList.remove(mod);
        save();
    }

    public String saveImage(File originalImage) {
        if (originalImage == null) {
            return null;
        }
        String fileName = System.currentTimeMillis() + "_" + originalImage.getName();
        Path dest = Paths.get(COVERS_DIR, fileName);
        try {
            Files.copy(originalImage.toPath(), dest);
            return dest.toString();
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Failed to save image", e);
            return null;
        }
    }

    public String downloadAndSaveImage(String imageUrl) {
        try {
            URI uri = new URI(imageUrl.trim());
            String scheme = uri.getScheme();
            if (scheme == null || (!scheme.equals("http") && !scheme.equals("https"))) {
                LOG.warning("Rejected non-HTTP image URL: " + imageUrl);
                return null;
            }

            URL url = uri.toURL();
            String fileName = "web_" + System.currentTimeMillis() + ".png";
            Path dest = Paths.get(COVERS_DIR, fileName);

            try (InputStream in = url.openStream()) {
                Files.copy(in, dest, StandardCopyOption.REPLACE_EXISTING);
            }
            return dest.toString();
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Failed to download image: " + imageUrl, e);
            return null;
        }
    }

    public static Path getDataDir() {
        return DATA_DIR;
    }
}