package barlas.noaa.buoy.notification;

import android.support.annotation.NonNull;
import android.support.annotation.Size;

import java.util.List;

public interface BuoyNotificationManager {

    /**
     * Send buoy notification.
     */
    void sendNotification(@NonNull @Size(min = 1) List<BuoyNotificationUnit> bnus);

}
