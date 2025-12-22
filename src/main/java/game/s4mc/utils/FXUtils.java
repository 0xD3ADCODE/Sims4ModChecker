package game.s4mc.utils;

import javafx.application.Platform;

import java.util.Timer;
import java.util.TimerTask;

public class FXUtils {

    public static void runLaterDelayed(Runnable runnable, long delay) {
        TimerTask task = new TimerTask() {
            @Override
            public void run() {
                Platform.runLater(runnable);
            }
        };
        new Timer().schedule(task, delay);
    }
}
