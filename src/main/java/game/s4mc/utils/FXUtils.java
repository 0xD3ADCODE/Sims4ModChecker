package game.s4mc.utils;

import javafx.application.Platform;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class FXUtils {
    private static final ScheduledExecutorService SCHEDULER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "s4mc-fx-delay");
        t.setDaemon(true);
        return t;
    });

    public static void runLaterDelayed(Runnable runnable, long delayMs) {
        SCHEDULER.schedule(() -> Platform.runLater(runnable), delayMs, TimeUnit.MILLISECONDS);
    }
}
