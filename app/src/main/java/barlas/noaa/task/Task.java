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
     * Register task observer.  {@link Runnable} is invoked upon each task completion.
     */
    void register(@NonNull Runnable observer);

    /**
     * Unregister task observer.
     */
    void unregister(@NonNull Runnable observer);

}
