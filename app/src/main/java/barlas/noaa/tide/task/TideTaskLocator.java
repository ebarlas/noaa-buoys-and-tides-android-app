package barlas.noaa.tide.task;

import android.support.annotation.NonNull;

/**
 * Locator interface for {@link TideTask}.
 */
public interface TideTaskLocator {

    /**
     * Get {@link TideTask} component.
     */
    @NonNull
    TideTask tideTask();

}
