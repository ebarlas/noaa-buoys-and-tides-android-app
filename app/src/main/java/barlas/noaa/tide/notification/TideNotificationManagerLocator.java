package barlas.noaa.tide.notification;

import android.support.annotation.NonNull;

/**
 * Locator interface for {@link TideNotificationManager}.
 */
public interface TideNotificationManagerLocator {

    /**
     * Get {@link TideNotificationManager} component.
     */
    @NonNull
    TideNotificationManager tideNotificationManager();

}
