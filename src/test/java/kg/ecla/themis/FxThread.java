package kg.ecla.themis;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import javafx.application.Platform;

/** Lets tests work with JavaFX: its objects may be changed only on its own thread. */
public final class FxThread {
    private static boolean started;

    private FxThread() {
    }

    /** JavaFX can be started only once, so all test classes share it. */
    public static synchronized void start() throws InterruptedException {
        if (started) {
            return;
        }
        CountDownLatch ready = new CountDownLatch(1);
        try {
            Platform.startup(ready::countDown);
            ready.await();
        } catch (IllegalStateException e) {
            // another test helper has already started JavaFX
        }
        Platform.setImplicitExit(false); // closing a test window must not stop JavaFX
        started = true;
    }

    /** Runs code on the JavaFX thread and waits for its result. */
    public static <T> T call(Callable<T> code) throws Exception {
        FutureTask<T> task = new FutureTask<>(code);
        Platform.runLater(task);
        return task.get();
    }
}
