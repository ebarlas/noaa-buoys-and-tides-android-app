package barlas.noaa.buoy.task;

import java.util.concurrent.Future;

/**
 * Data-collection task for buoy observations.
 */
public interface BuoyTask {

    /**
     * Start data-collection task.
     */
    Future<?> start();

}
