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

}
