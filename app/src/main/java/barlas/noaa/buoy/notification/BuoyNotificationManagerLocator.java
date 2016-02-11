package barlas.noaa.buoy.notification;

import android.support.annotation.NonNull;

/**
 * Locator interface for {@link BuoyNotificationManager}.
 */
public interface BuoyNotificationManagerLocator {

    /**
     * Get {@link BuoyNotificationManager} component.
     */
    @NonNull
    BuoyNotificationManager buoyNotificationManager();

}
