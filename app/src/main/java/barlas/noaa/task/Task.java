package barlas.noaa.task;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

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
     * Start data-collection task.
     */
    @NonNull
    Future<?> start(@Nullable String client);

    /**
     * Register task observer.
     */
    void register(@NonNull TaskListener listener);

    /**
     * Unregister task observer.
     */
    void unregister(@NonNull TaskListener listener);

}
