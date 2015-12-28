package barlas.noaa.buoy.task;

import android.support.annotation.NonNull;

/**
 * Locator interface for {@link BuoyTask}.
 */
public interface BuoyTaskLocator {

    /**
     * Get {@link BuoyTask} component.
     */
    @NonNull
    BuoyTask buoyTask();

}
