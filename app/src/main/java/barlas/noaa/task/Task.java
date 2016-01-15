package barlas.noaa.task;

import android.support.annotation.NonNull;

import java.util.concurrent.Future;

/**
 * Data-collection task.
 */
public interface Task {

    /**
     * Start data-collection task.
     */
    @NonNull
    Future<?> start();

    /**
     * Register task observer.
     */
    void register(@NonNull TaskListener listener);

    /**
     * Unregister task observer.
     */
    void unregister(@NonNull TaskListener listener);

}
