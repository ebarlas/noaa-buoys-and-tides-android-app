package barlas.noaa.tide.task;

import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.TaskStackBuilder;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.support.v4.app.NotificationCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import barlas.noaa.R;
import barlas.noaa.android.activity.DrawerMainActivity;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;
import barlas.noaa.settings.SettingsManager;
import barlas.noaa.settings.SettingsManagerLocator;
import barlas.noaa.sound.SoundRepository;
import barlas.noaa.tide.Tide;
import barlas.noaa.tide.TideStation;
import barlas.noaa.tide.db.TideRule;

public class TideNotificationPublisher extends BroadcastReceiver {

    private static final String EXTRA_TYPE = "type";

    private static final int REQUEST_CODE_PENDING_INTENT = 75;

    private static final String EXTRA_STATION = "station";
    private static final String EXTRA_TIDE = "tide";
    private static final String EXTRA_RULE = "rule";

    private static final long[] VIBRATE_PATTERN = {1000, 500};
    private static final int COLOR = Color.argb(0, 33, 150, 243);

    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("EEE, MMM d, h:mm a", Locale.ENGLISH);

    private static final String TEMPLATE_TITLE_HIGH_TIDE = "%s High Tide";
    private static final String TEMPLATE_TITLE_LOW_TIDE = "%s Low Tide";
    private static final String TEMPLATE_DESC_TIDE_HEIGHT = "%.2f ft @ %s";

    @Override
    public void onReceive(Context context, Intent intent) {
        Logger logger = ((LoggerLocator) context.getApplicationContext()).logger();
        SettingsManager settingsManager = ((SettingsManagerLocator) context.getApplicationContext()).settingsManager();

        TideStation station = (TideStation) intent.getSerializableExtra(EXTRA_STATION);
        Tide tide = (Tide) intent.getSerializableExtra(EXTRA_TIDE);
        TideRule rule = (TideRule) intent.getSerializableExtra(EXTRA_RULE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context)
                .setSmallIcon(R.drawable.tide)
                .setColor(COLOR)
                .setContentTitle(rule.getName())
                .setContentText(String.format(tide.isHigh() ? TEMPLATE_TITLE_HIGH_TIDE : TEMPLATE_TITLE_LOW_TIDE, station.getName()))
                .setSubText(String.format(TEMPLATE_DESC_TIDE_HEIGHT, tide.getLevel(), format(tide.getTime())))
                .setContentIntent(tideFragmentPendingIntent(context));

        if (!settingsManager.isSilentAfterHours(System.currentTimeMillis())) {
            builder.setSound(soundUri(context, rule.getSound())).setVibrate(VIBRATE_PATTERN);
        }

        NotificationManager mNotificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        mNotificationManager.notify(station.hashCode(), builder.build());
        logger.info("notification sent for [" + station + "] " + (tide.isHigh() ? "[high]" : "[low]") + " tide at [" + new Date(tide.getTime()) + "]");
    }

    private PendingIntent tideFragmentPendingIntent(Context context) {
        Intent intent = new Intent(context, DrawerMainActivity.class);
        intent.putExtra(EXTRA_TYPE, "TIDE");
        TaskStackBuilder stackBuilder = TaskStackBuilder.create(context);
        stackBuilder.addNextIntent(intent);
        return stackBuilder.getPendingIntent(REQUEST_CODE_PENDING_INTENT, PendingIntent.FLAG_CANCEL_CURRENT);
    }

    private Uri soundUri(Context context, String name) {
        return Uri.parse("android.resource://" + context.getPackageName() + "/" + SoundRepository.findResource(name));
    }

    private static String format(long time) {
        return DATE_FORMAT.format(new Date(time));
    }

}
