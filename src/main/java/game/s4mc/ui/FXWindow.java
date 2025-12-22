package game.s4mc.ui;

import com.pixelduke.window.ThemeWindowManager;
import com.pixelduke.window.ThemeWindowManagerFactory;
import com.pixelduke.window.Win10ThemeWindowManager;
import com.pixelduke.window.Win11ThemeWindowManager;
import game.s4mc.App;
import javafx.application.Platform;
import javafx.event.EventHandler;
import javafx.scene.Scene;
import javafx.scene.control.Dialog;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;

import java.util.Objects;
import java.util.function.Consumer;

public class FXWindow {

    private static final Consumer<javafx.stage.Window> eventHandlerConsumer = (window) -> {
        EventHandler<WindowEvent> eventHandler = new EventHandler<>() {
            @Override
            public void handle(WindowEvent windowEvent) {
                try {
                    Platform.runLater(() -> {
                        window.removeEventFilter(WindowEvent.WINDOW_SHOWING, this);
                        ThemeWindowManager themeWindowManager = ThemeWindowManagerFactory.create();
                        if (themeWindowManager instanceof Win11ThemeWindowManager manager) {
                            manager.setDarkModeForWindowFrame(window, true);
                            manager.setWindowBackdrop(window, Win11ThemeWindowManager.Backdrop.ACRYLIC);
                            manager.setWindowCornerPreference(window, Win11ThemeWindowManager.CornerPreference.ROUND);
                        } else if (themeWindowManager instanceof Win10ThemeWindowManager manager) {
                            manager.setDarkModeForWindowFrame(window, true);
                        }
                    });
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        };
        window.addEventHandler(WindowEvent.WINDOW_SHOWING, eventHandler);
    };

    public static void addStageIcon(Stage stage) {
        stage.getIcons().add(new Image("icon.png"));
    }

    public static <T> void addStageIcon(Dialog<T> dialog) {
        addStageIcon((Stage) dialog.getDialogPane().getScene().getWindow());
    }

    public static void installStyle(Scene scene) {
        scene.getStylesheets().add(Objects.requireNonNull(App.class.getResource("/style.css")).toExternalForm());
    }

    public static void applyWindowTheme(Window window) {
        eventHandlerConsumer.accept(window);
    }

    public static <T> void applyWindowTheme(Dialog<T> dialog) {
        eventHandlerConsumer.accept(dialog.getDialogPane().getScene().getWindow());
    }
}
