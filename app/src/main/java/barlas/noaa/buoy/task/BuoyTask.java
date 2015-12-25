package barlas.noaa.buoy.task;

import android.support.annotation.NonNull;

import java.util.concurrent.Future;

import barlas.noaa.buoy.Buoy;

/**
 * Data-collection task for buoy observations.
 */
public interface BuoyTask {

    /**
     * Enable collection for target {@link Buoy}.
     */
    void enable(@NonNull Buoy buoy);

    /**
     * Disable collection for target {@link Buoy}.
     */
    void disable(@NonNull Buoy buoy);

    /**
     * Start data-collection task.
     */
    Future<?> start();

}
