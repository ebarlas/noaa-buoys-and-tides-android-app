package barlas.noaa.buoy.db;

import android.support.annotation.NonNull;

/**
 * Locator interface for {@link BuoyDb} and {@link AsyncBuoyDb}.
 */
public interface BuoyDbLocator {

    /**
     * Get {@link BuoyDb} component.
     */
    @NonNull
    BuoyDb buoyDb();

    /**
     * Get {@link AsyncBuoyDb} component.
     */
    @NonNull
    AsyncBuoyDb asyncBuoyDb();

}
