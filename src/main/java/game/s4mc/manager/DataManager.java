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

public class DataManager {
    private static DataManager instance;

    private static final String MODS_FILE = "mods.json";
    private static final String RULES_FILE = "rules.json";
    private static final String COVERS_DIR = "covers";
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
    }

    private void createDirs() {
        try {
            Files.createDirectories(Paths.get(COVERS_DIR));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void save() {
        try {
            mapper.writerWithDefaultPrettyPrinter().writeValue(new File(MODS_FILE), modList);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void load() {
        modList.addAll(loadJson(MODS_FILE, mapper.getTypeFactory().constructCollectionType(List.class, Mod.class)));
        reloadRules();
    }

    public void reloadRules() {
        rulesList.clear();
        rulesList.addAll(
                // Schema.org -> <span itemprop="version">...</span>
                new Rule(
                        "019b4232-629f-7994-9bfa-ab02357b5005",
                        "Synthira",
                        "Itemprop->Version",
                        Strategy.CSS_TEXT,
                        "[itemprop=version]"
                ),

                // Версия файла: ...
                new Rule(
                        "019b4232-7e56-7f5d-9c74-e13c51a42a5d",
                        "Synthira",
                        "Версия файла",
                        Strategy.REGEX_HTML,
                        "Версия файла:\\s*<[^>]+>([^<]+)"
                ),

                // Обновлено: ...
                new Rule(
                        "019b4232-8e16-797e-9fb9-f05a9e2a4811",
                        "Synthira",
                        "Дата обновления", Strategy.REGEX_TEXT,
                        "Обновлено:\\s*(\\d{2}\\.\\d{2}\\.\\d{4}(?:,\\s*\\d{2}:\\d{2})?)"
                ),

                // Обновлена версия X
                new Rule(
                        "019b4232-b0ee-7cb6-9bc6-27f938ba8c55",
                        "Synthira", "Обновлена версия",
                        Strategy.REGEX_TEXT,
                        "Обновлена версия\\s+([0-9a-zA-Z\\./]+)"
                ),

                // v1.0.0
                new Rule(
                        "019b4232-c111-75b5-8b44-54943df3509f",
                        "Synthira",
                        "vX.X.X",
                        Strategy.REGEX_TEXT,
                        "v?(\\d+\\.\\d+(?:\\.\\d+)?)"
                )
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
            e.printStackTrace();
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
            e.printStackTrace();
            return null;
        }
    }

    public String downloadAndSaveImage(String imageUrl) {
        try {
            URL url = new URI(imageUrl.trim()).toURL();
            String fileName = "web_" + System.currentTimeMillis() + ".png";
            Path dest = Paths.get(COVERS_DIR, fileName);

            try (InputStream in = url.openStream()) {
                Files.copy(in, dest, StandardCopyOption.REPLACE_EXISTING);
            }
            return dest.toString();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}