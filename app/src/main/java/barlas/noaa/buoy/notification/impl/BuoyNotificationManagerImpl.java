package barlas.noaa.buoy.notification.impl;

import android.app.Activity;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.TaskStackBuilder;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.support.annotation.NonNull;
import android.support.annotation.Size;
import android.support.v4.app.NotificationCompat;
import android.text.TextUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import barlas.noaa.R;
import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.BuoyRule;
import barlas.noaa.buoy.notification.BuoyNotificationManager;
import barlas.noaa.buoy.notification.BuoyNotificationUnit;
import barlas.noaa.logger.Logger;
import barlas.noaa.settings.SettingsManager;
import barlas.noaa.sound.SoundRepository;

public class BuoyNotificationManagerImpl implements BuoyNotificationManager {

    private static final int REQUEST_CODE_PENDING_INTENT = 75;

    private static final String TEMPLATE_DESC_WAVE_HEIGHT = "%.1f ft @ %.1f sec on %s";

    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("EEE, MMM d, h:mm a", Locale.ENGLISH);

    private static final long[] VIBRATE_PATTERN = {1000, 500};
    private static final int COLOR = Color.argb(0, 33, 150, 243);

    private final Context context;
    private final Logger logger;
    private final SettingsManager settingsManager;
    private final Class<? extends Activity> activityClass;

    public BuoyNotificationManagerImpl(Context context, Logger logger, SettingsManager settingsManager, Class<? extends Activity> activityClass) {
        this.context = context;
        this.logger = logger;
        this.settingsManager = settingsManager;
        this.activityClass = activityClass;
    }

    @Override
    public void sendNotification(@NonNull @Size(min = 1) List<BuoyNotificationUnit> bnus) {
        List<NotificationGroup> groups = convert(bnus);

        if (groups.size() == 1) {
            NotificationGroup group = groups.get(0);
            if (group.bnus.size() == 1) {
                BuoyNotificationUnit bnu = group.bnus.get(0);
                doSendNotification(bnu.getBuoy(), bnu.getObservation(), group.rule);
            } else {
                doSendNotification(group);
            }
        } else {
            doSendNotification(groups);
        }
    }

    private void doSendNotification(List<NotificationGroup> groups) {
        Set<String> ruleNames = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (NotificationGroup group : groups) {
            ruleNames.add(group.rule.getName());
        }

        Set<String> buoyNames = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (NotificationGroup group : groups) {
            for (BuoyNotificationUnit bnu : group.bnus) {
                buoyNames.add(bnu.getBuoy().getName());
            }
        }

        NotificationCompat.Builder mBuilder = new NotificationCompat.Builder(context)
                .setColor(COLOR)
                .setSmallIcon(R.drawable.buoy)
                .setContentTitle(groups.size() + " new buoy alerts")
                .setContentText(TextUtils.join(", ", ruleNames))
                .setSubText(TextUtils.join(", ", buoyNames))
                .setContentIntent(buoyFragmentPendingIntent());

        if (includeSoundAndVibration()) {
            mBuilder.setSound(soundUri(findFirstSound(groups))).setVibrate(VIBRATE_PATTERN);
        }

        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        notificationManager.notify(ruleNames.hashCode(), mBuilder.build());

        logger.info("sent buoy notification with " + groups.size() + " alerts");
    }

    private void doSendNotification(NotificationGroup group) {
        BuoyRule rule = group.rule;

        Set<String> buoyNames = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (BuoyNotificationUnit bnu : group.bnus) {
            buoyNames.add(bnu.getBuoy().getName());
        }

        NotificationCompat.Builder mBuilder = new NotificationCompat.Builder(context)
                .setColor(COLOR)
                .setSmallIcon(R.drawable.buoy)
                .setContentTitle(rule.getName())
                .setContentText(TextUtils.join(", ", buoyNames))
                .setContentIntent(buoyFragmentPendingIntent());

        if (includeSoundAndVibration()) {
            mBuilder.setSound(soundUri(rule.getSound())).setVibrate(VIBRATE_PATTERN);
        }

        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        notificationManager.notify(group.rule.getName().hashCode(), mBuilder.build());

        logger.info("sent [" + rule.getName() + "] buoy notification");
    }

    private void doSendNotification(Buoy buoy, BuoyObservation observation, BuoyRule rule) {
        String text = String.format(TEMPLATE_DESC_WAVE_HEIGHT,
                observation.getWaveHeight(),
                observation.getDominantPeriod(),
                format(observation.getTime()));

        NotificationCompat.Builder mBuilder = new NotificationCompat.Builder(context)
                .setColor(COLOR)
                .setSmallIcon(R.drawable.buoy)
                .setContentTitle(rule.getName())
                .setContentText(buoy.getName())
                .setSubText(text)
                .setContentIntent(buoyFragmentPendingIntent());

        if (includeSoundAndVibration()) {
            mBuilder.setSound(soundUri(rule.getSound())).setVibrate(VIBRATE_PATTERN);
        }

        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        notificationManager.notify(rule.getName().hashCode(), mBuilder.build());

        logger.info("sent [" + rule.getName() + "] buoy notification");
    }

    private String findFirstSound(List<NotificationGroup> groups) {
        for (NotificationGroup group : groups) {
            String sound = group.rule.getSound();
            if (sound != null) {
                return sound;
            }
        }

        return null;
    }

    private Uri soundUri(String name) {
        return Uri.parse("android.resource://" + context.getPackageName() + "/" + SoundRepository.findResource(name));
    }

    private PendingIntent buoyFragmentPendingIntent() {
        Intent intent = new Intent(context, activityClass);
        TaskStackBuilder stackBuilder = TaskStackBuilder.create(context);
        stackBuilder.addNextIntent(intent);
        return stackBuilder.getPendingIntent(REQUEST_CODE_PENDING_INTENT, PendingIntent.FLAG_CANCEL_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static synchronized String format(long time) {
        return DATE_FORMAT.format(new Date(time));
    }

    private boolean includeSoundAndVibration() {
        return !settingsManager.isSilentAfterHours(System.currentTimeMillis());
    }

    private static List<NotificationGroup> convert(List<BuoyNotificationUnit> bnus) {
        Map<String, NotificationGroup> groups = new HashMap<>();
        for (BuoyNotificationUnit bnu : bnus) {
            for (BuoyRule rule : bnu.getRules()) {
                NotificationGroup group = groups.get(rule.getName());
                if (group == null) {
                    group = new NotificationGroup(rule, new ArrayList<BuoyNotificationUnit>());
                    groups.put(rule.getName(), group);
                }

                group.bnus.add(bnu);
            }
        }

        List<NotificationGroup> list = new ArrayList<>(groups.values());
        Collections.sort(list, new Comparator<NotificationGroup>() {
            @Override
            public int compare(NotificationGroup lhs, NotificationGroup rhs) {
                return lhs.rule.getName().compareToIgnoreCase(rhs.rule.getName());
            }
        });

        return list;
    }

    private static class NotificationGroup {
        final BuoyRule rule;
        final List<BuoyNotificationUnit> bnus;

        NotificationGroup(BuoyRule rule, List<BuoyNotificationUnit> bnus) {
            this.rule = rule;
            this.bnus = bnus;
        }
    }

}
