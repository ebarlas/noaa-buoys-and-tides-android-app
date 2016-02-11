package barlas.noaa.tide.notification;

import android.support.annotation.NonNull;

import barlas.noaa.tide.Tide;
import barlas.noaa.tide.TideStation;
import barlas.noaa.tide.db.TideRule;

public interface TideNotificationManager {

    /**
     * Schedule tide notification.
     */
    void scheduleNotification(@NonNull TideStation station, @NonNull Tide tide, @NonNull TideRule rule);

    /**
     * Cancel tide notifications.
     */
    void cancelNotifications(@NonNull TideStation station);

    /**
     * Send tide notification.
     */
    void sendNotification(@NonNull TideStation station, @NonNull Tide tide, @NonNull TideRule rule);

}
