package barlas.noaa.tide.db;

import android.support.annotation.NonNull;

/**
 * Locator interface for {@link TideDb} and {@link AsyncTideDb}.
 */
public interface TideDbLocator {

    /**
     * Get {@link TideDb} component.
     */
    @NonNull
    TideDb tideDb();

    /**
     * Get {@link AsyncTideDb} component.
     */
    @NonNull
    AsyncTideDb asyncTideDb();

}
