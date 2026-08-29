package game.s4mc;

import atlantafx.base.theme.*;
import game.s4mc.cell.ModListCell;
import game.s4mc.dialog.ModDialog;
import game.s4mc.i18n.I18N;
import game.s4mc.manager.DataManager;
import game.s4mc.model.Mod;
import game.s4mc.service.VersionChecker;
import game.s4mc.ui.FXWindow;
import game.s4mc.utils.AppUtils;
import game.s4mc.utils.FXUtils;
import game.s4mc.utils.NodeUtils;
import game.s4mc.utils.ReflectionUtils;
import javafx.application.Application;
import javafx.application.HostServices;
import javafx.application.Platform;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.WindowEvent;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignP;

import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.BiConsumer;
import java.util.prefs.Preferences;

public class App extends Application {
    private static final Preferences PREFERENCES = Preferences.userNodeForPackage(App.class);
    private static final String APP_LANGUAGE_KEY = "app_language";
    private static final String APP_THEME_KEY = "app_theme";

    private static HostServices hostServices;

    private Stage primaryStage;

    private ListView<Mod> listView;
    private FilteredList<Mod> filteredMods;

    private final BiConsumer<Boolean, Mod> onDialogResult = (isEditing, resultMod) -> {
        if (!isEditing) {
            DataManager.getInstance().add(resultMod);
        } else {
            listView.refresh();
        }
    };

    @Override
    public void init() {
        Application.setUserAgentStylesheet(new CupertinoDark().getUserAgentStylesheet());
        I18N.load();
        hostServices = getHostServices();
    }

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        primaryStage.setOpacity(0.001);

        FXWindow.addStageIcon(primaryStage);
        FXWindow.applyWindowTheme(primaryStage);

        DataManager.getInstance().load();

        filteredMods = new FilteredList<>(DataManager.getInstance().getModList(), _ -> true);
        listView = new ListView<>(filteredMods);
        listView.getStyleClass().add("transparent-list-view");
        listView.setCellFactory(_ -> new ModListCell(
                mod -> DataManager.getInstance().remove(mod),
                mod -> ModDialog.showModDialog(primaryStage, mod, onDialogResult)
        ));

        BorderPane root = new BorderPane();
        root.setTop(createTopBar());
        root.setCenter(listView);

        Scene scene = new Scene(root, 1200, 800);
        scene.setFill(Color.rgb(0, 0, 0, 0.01));
        FXWindow.installStyle(scene);

        primaryStage.setTitle("Sims 4 Mod Checker");
        primaryStage.initStyle(StageStyle.UNIFIED);
        primaryStage.setScene(scene);
        primaryStage.addEventHandler(WindowEvent.WINDOW_SHOWING, event -> FXUtils.runLaterDelayed(() -> primaryStage.setOpacity(1.0), 500));
        primaryStage.show();
    }

    private TextField createSearchField() {
        TextField searchField = new TextField();
        searchField.promptTextProperty().bind(I18N.getStringProperty("i18n.search_name_or_desc"));
        searchField.setPrefWidth(300);

        searchField.textProperty().addListener((_, _, newValue) -> {
            filteredMods.setPredicate(mod -> {
                if (newValue == null || newValue.isEmpty()) return true;
                String lowerCaseFilter = newValue.toLowerCase();
                return mod.getName().toLowerCase().contains(lowerCaseFilter) ||
                        mod.getDescription().toLowerCase().contains(lowerCaseFilter);
            });
        });

        return searchField;
    }

    private List<Button> createTopBarButtons() {
        Button btnAdd = NodeUtils.createIconButton(MaterialDesignP.PLUS_CIRCLE, I18N.getStringProperty("i18n.add_mod"));
        btnAdd.setOnAction(e -> ModDialog.showModDialog(primaryStage, null, onDialogResult));

        Button btnUpdateAll = NodeUtils.createIconButton(MaterialDesignC.CLOUD_REFRESH_VARIANT, I18N.getStringProperty("i18n.check_all_updates"));
        btnUpdateAll.setContentDisplay(ContentDisplay.LEFT);
        btnUpdateAll.setOnAction(_ -> {
            List<Mod> checkQueue = DataManager.getInstance()
                    .getModList()
                    .stream()
                    .filter(mod -> mod.getModUrl() != null && !mod.getModUrl().isEmpty() && mod.getVersionRuleUUID() != null)
                    .toList();

            if (checkQueue.isEmpty()) {
                return;
            }

            btnUpdateAll.setDisable(true);
            processNextMod(checkQueue, 0, btnUpdateAll);
        });

        return List.of(btnAdd, btnUpdateAll);
    }

    private List<Node> createTopBarSettings() {
        ComboBox<String> languageSelector = new ComboBox<>();
        languageSelector.promptTextProperty().bind(I18N.getStringProperty("i18n.app_language"));
        languageSelector.setPrefWidth(120);
        languageSelector.setMaxWidth(120);
        languageSelector.getItems().addAll(
                "English",
                "한국어",
                "Русский",
                "Українська"
        );

        languageSelector.getSelectionModel().selectedItemProperty().addListener((_, _, newValue) -> {
            PREFERENCES.put(APP_LANGUAGE_KEY, newValue);
            I18N.load(AppUtils.getLanguageCodeFromName(newValue));
        });
        languageSelector.getSelectionModel().select(PREFERENCES.get(APP_LANGUAGE_KEY, AppUtils.getSystemLanguageName()));

        ComboBox<String> themeSelector = new ComboBox<>();
        themeSelector.promptTextProperty().bind(I18N.getStringProperty("i18n.app_theme"));
        themeSelector.setMaxWidth(200);
        themeSelector.getItems().addAll(
                CupertinoDark.class.getSimpleName(),
                CupertinoLight.class.getSimpleName(),
                NordDark.class.getSimpleName(),
                NordLight.class.getSimpleName(),
                PrimerDark.class.getSimpleName(),
                PrimerLight.class.getSimpleName(),
                Dracula.class.getSimpleName()
        );

        themeSelector.getSelectionModel().selectedItemProperty().addListener((_, _, newValue) -> {
            PREFERENCES.put(APP_THEME_KEY, newValue);
            changeTheme(newValue);
        });
        themeSelector.getSelectionModel().select(PREFERENCES.get(APP_THEME_KEY, CupertinoDark.class.getSimpleName()));

        return List.of(languageSelector, themeSelector);
    }

    private void changeTheme(String themeClassName) {
        String className = "atlantafx.base.theme." + themeClassName;
        Optional.ofNullable(ReflectionUtils.newInstance(className))
                .map(Theme.class::cast)
                .map(Theme::getUserAgentStylesheet)
                .ifPresent(Application::setUserAgentStylesheet);
    }

    private HBox createTopBar() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topBar = new HBox(10);
        topBar.getChildren().addAll(createTopBarButtons());
        topBar.getChildren().addAll(createSearchField(), spacer);
        topBar.getChildren().addAll(createTopBarSettings());
        topBar.setPadding(new Insets(10));
        topBar.setPrefHeight(50);
        topBar.setAlignment(Pos.CENTER_LEFT);

        return topBar;
    }

    private void processNextMod(List<Mod> queue, int index, Button btnControl) {
        if (index >= queue.size()) {
            Platform.runLater(() -> {
                btnControl.setText("");
                btnControl.setDisable(false);
                listView.refresh();
            });
            return;
        }

        Mod mod = queue.get(index);

        Platform.runLater(() -> {
            listView.scrollTo(mod);
            btnControl.setText(String.format("[%d/%d]: %s", index + 1, queue.size(), mod.getName()));
        });

        VersionChecker.checkVersion(mod.getModUrl(), mod.getVersionRuleUUID())
                .thenAccept(remoteVersion -> {
                    Platform.runLater(() -> {
                        if (remoteVersion != null) {
                            boolean match = VersionChecker.versionsMatch(mod.getVersion(), remoteVersion);
                            mod.setUpToDate(match);
                            if (!match) {
                                mod.setNewVersion(remoteVersion);
                            }
                            listView.refresh();
                            DataManager.getInstance().save();
                        }
                    });
                })
                .whenComplete((_, _) -> {
                    ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
                        Thread t = new Thread(r, "s4mc-rate-limit");
                        t.setDaemon(true);
                        return t;
                    });
                    scheduler.schedule(
                            () -> processNextMod(queue, index + 1, btnControl),
                            VersionChecker.getRateLimitMs(),
                            java.util.concurrent.TimeUnit.MILLISECONDS
                    );
                    scheduler.shutdown();
                });
    }

    public static void openURI(URI uri) {
        if (uri != null) {
            hostServices.showDocument(uri.toString());
        }
    }
}
