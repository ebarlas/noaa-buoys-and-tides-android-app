package barlas.noaa.tide.notification;

import android.support.annotation.WorkerThread;

@WorkerThread
public interface TideNotificationScheduler {

    /**
     * Schedule notifications for all tide stations and tide rules.
     */
    void scheduleNotifications();

}
