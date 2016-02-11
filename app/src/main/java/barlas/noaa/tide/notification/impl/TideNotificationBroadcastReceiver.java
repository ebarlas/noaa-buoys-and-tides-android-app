package barlas.noaa.tide.notification.impl;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import barlas.noaa.tide.Tide;
import barlas.noaa.tide.TideStation;
import barlas.noaa.tide.db.TideRule;
import barlas.noaa.tide.notification.TideNotificationManager;
import barlas.noaa.tide.notification.TideNotificationManagerLocator;

public class TideNotificationBroadcastReceiver extends BroadcastReceiver {

    private static final String EXTRA_STATION = "station";
    private static final String EXTRA_TIDE = "tide";
    private static final String EXTRA_RULE = "rule";

    @Override
    public void onReceive(Context context, Intent intent) {
        TideNotificationManager notificationManager = ((TideNotificationManagerLocator) context.getApplicationContext()).tideNotificationManager();

        TideStation station = (TideStation) intent.getSerializableExtra(EXTRA_STATION);
        Tide tide = (Tide) intent.getSerializableExtra(EXTRA_TIDE);
        TideRule rule = (TideRule) intent.getSerializableExtra(EXTRA_RULE);

        // send the notification!
        notificationManager.sendNotification(station, tide, rule);

        // run tide service
        Intent serviceIntent = new Intent(context, TideNotificationService.class);
        context.startService(serviceIntent);
    }

}
