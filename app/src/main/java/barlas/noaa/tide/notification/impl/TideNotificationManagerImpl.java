package barlas.noaa.tide.notification.impl;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.TaskStackBuilder;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.support.annotation.NonNull;
import android.support.v4.app.NotificationCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import barlas.noaa.R;
import barlas.noaa.logger.Logger;
import barlas.noaa.settings.SettingsManager;
import barlas.noaa.sound.SoundRepository;
import barlas.noaa.tide.Tide;
import barlas.noaa.tide.TideStation;
import barlas.noaa.tide.db.TideRule;
import barlas.noaa.tide.notification.TideNotificationManager;

public class TideNotificationManagerImpl implements TideNotificationManager {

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

    @NonNull
    private final Context context;
    @NonNull
    private final Logger logger;
    @NonNull
    private final SettingsManager settingsManager;
    @NonNull
    private final Class<? extends Activity> activityClass;

    public TideNotificationManagerImpl(@NonNull Context context, @NonNull Logger logger, @NonNull SettingsManager settingsManager, @NonNull Class<? extends Activity> activityClass) {
        this.context = context;
        this.logger = logger;
        this.settingsManager = settingsManager;
        this.activityClass = activityClass;
    }

    @Override
    public void scheduleNotification(@NonNull TideStation station, @NonNull Tide tide, @NonNull TideRule rule) {
        // build pending intent
        Intent alarmIntent = new Intent(context, TideNotificationBroadcastReceiver.class);
        alarmIntent.putExtra(EXTRA_STATION, station);
        alarmIntent.putExtra(EXTRA_TIDE, tide);
        alarmIntent.putExtra(EXTRA_RULE, rule);

        // check existence of existing broadcast
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, station.hashCode(), alarmIntent, PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pendingIntent != null) {
            logger.info("tide notification already scheduled for [" + station + "]");
        }

        // build new broadcast pending intent
        pendingIntent = PendingIntent.getBroadcast(context, station.hashCode(), alarmIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        // schedule broadcast
        AlarmManager alarmMgr = (AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
        alarmMgr.set(AlarmManager.RTC, tide.getTime(), pendingIntent);

        logger.info("scheduled [" + station + "] tide notification at [" + new Date(tide.getTime()) + "]");
    }

    @Override
    public void cancelNotifications(@NonNull TideStation station) {
        Intent alarmIntent = new Intent(context, TideNotificationBroadcastReceiver.class);

        // exist early if no scheduled broadcast
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, station.hashCode(), alarmIntent, PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pendingIntent == null) {
            return;
        }

        // cancel scheduled broadcast
        AlarmManager alarmMgr = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        alarmMgr.cancel(pendingIntent);

        logger.info("cancelled [" + station + "] tide notification");
    }

    @Override
    public void sendNotification(@NonNull TideStation station, @NonNull Tide tide, @NonNull TideRule rule) {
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
        Intent intent = new Intent(context, activityClass);
        TaskStackBuilder stackBuilder = TaskStackBuilder.create(context);
        stackBuilder.addNextIntent(intent);
        return stackBuilder.getPendingIntent(REQUEST_CODE_PENDING_INTENT, PendingIntent.FLAG_CANCEL_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private Uri soundUri(Context context, String name) {
        return Uri.parse("android.resource://" + context.getPackageName() + "/" + SoundRepository.findResource(name));
    }

    private static String format(long time) {
        return DATE_FORMAT.format(new Date(time));
    }
}
