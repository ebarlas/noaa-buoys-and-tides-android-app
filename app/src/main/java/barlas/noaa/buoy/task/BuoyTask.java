package barlas.noaa.buoy.task;

import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.TaskStackBuilder;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.support.annotation.NonNull;
import android.support.v4.app.NotificationCompat;
import android.text.TextUtils;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

import barlas.noaa.R;
import barlas.noaa.android.activity.BuoyActivity;
import barlas.noaa.android.activity.DrawerMainActivity;
import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyConfiguration;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.BuoyRule;
import barlas.noaa.buoy.Buoys;
import barlas.noaa.buoy.client.BuoyClient;
import barlas.noaa.buoy.db.BuoyDb;
import barlas.noaa.http.Modified;
import barlas.noaa.logger.Logger;
import barlas.noaa.task.TaskSupport;
import barlas.noaa.units.ConversionUtil;

public class BuoyTask extends TaskSupport {

    private static final String EXTRA_BUOY = "buoy";
    private static final String EXTRA_TYPE = "type";

    private static final String TYPE_ALERT = "ALERT";

    private static final int REQUEST_CODE_PENDING_INTENT = 75;

    private static final String TEMPLATE_DESC_WAVE_HEIGHT = "%.1f ft @ %.1f sec on %s";

    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("EEE, MMM d, h:mm a", Locale.ENGLISH);

    private static final long[] VIBRATE_PATTERN = {1000, 500};

    /**
     * {@link BuoyObservation} data interval.  New observations are produced at this frequency,
     */
    private static final long OBSERVATION_INTERVAL = TimeUnit.HOURS.toMillis(1);

    @NonNull
    private final BuoyDb db;
    @NonNull
    private final BuoyClient client;
    @NonNull
    private final Uri sound;

    public BuoyTask(@NonNull Context context, @NonNull Logger logger, @NonNull BuoyDb db, @NonNull BuoyClient client) {
        super(context, logger, "buoy");
        this.db = db;
        this.client = client;
        this.sound = Uri.parse("android.resource://" + context.getPackageName() + "/" + R.raw.rhea);
    }

    @Override
    protected void execute() throws IOException {
        Collection<BuoyRule> rules = db.getRules(true).values();
        List<BuoyConfiguration> buoys = db.getConfigurations(true);

        List<NotificationPart> parts = new ArrayList<>();
        for (BuoyConfiguration buoy : buoys) {
            NotificationPart part = update(buoy.getId(), filterRules(rules, buoy.getId()));
            if (part != null) {
                parts.add(part);
            }
        }

        if (!parts.isEmpty()) {
            sendNotification(convert(parts));
        }
    }

    private static List<BuoyRule> filterRules(Collection<BuoyRule> rules, String buoyId) {
        List<BuoyRule> filtered = new ArrayList<>();
        for (BuoyRule rule : rules) {
            if (rule.getBuoyIds().contains(buoyId)) {
                filtered.add(rule);
            }
        }
        return filtered;
    }

    private NotificationPart update(String buoyId, List<BuoyRule> rules) throws IOException {
        Buoy buoy = Buoys.getBuoy(buoyId);

        // get most recent observation record
        BuoyObservation mostRecent = db.getObservation(buoyId);

        // verify that most recent observation is sufficiently old
        long elapsed;
        if (mostRecent != null && (elapsed = System.currentTimeMillis() - mostRecent.getTime()) < OBSERVATION_INTERVAL) {
            logger.info("most recent observation for [" + buoy + "] is from [" + ConversionUtil.formatTimeAsHoursAndMinutes(elapsed) + "] ago");
            return null;
        }

        // verify sufficient time has elapsed since last data-collection
        if (!ready(buoyId)) {
            logger.info("insufficient time since previous collection for [" + buoy + "]");
            return null;
        }

        // download buoy observations
        String lastModified = getLastModified(buoyId);
        logger.info("downloading buoy observations, lastModified is [" + lastModified + "] for [" + buoy + "]");

        // exit if no data returned
        Modified<List<BuoyObservation>> modified = client.getFortyFiveDayIfModified(buoyId, lastModified);
        if (modified == null) {
            logger.info("not modified since last query for [" + buoy + "]");
            return null;
        }

        // record last-modified time
        List<BuoyObservation> observations = modified.getValue();
        logger.info("downloaded [" + observations.size() + "] observations for [" + buoy + "]");
        setLastModified(buoyId, modified.getLastModified());

        // remove observations without wave metrics (wind-only, for example)
        filterObservationsWithoutWaveMetrics(observations);
        if (observations.isEmpty()) {
            return null;
        }

        // no change in observation data
        if (mostRecent != null && mostRecent.getTime() == observations.get(0).getTime()) {
            return null;
        }

        // replace data set for buoy
        db.setObservations(buoyId, observations);
        logger.info("stored observations for [" + buoy + "]");
        notifyProgress(buoyId);

        List<BuoyRule> list = new ArrayList<>();
        for (BuoyRule rule : rules) {
            if (rule.evaluate(observations)) {
                logger.info("rule [" + rule.getName() + "] evaluated to true for buoy [" + buoy + "]");
                list.add(rule);
            }
        }

        return list.isEmpty() ? null : new NotificationPart(new BuoyTuple(buoy, observations.get(0)), list);
    }

    private static void filterObservationsWithoutWaveMetrics(List<BuoyObservation> observations) {
        Iterator<BuoyObservation> it = observations.iterator();
        while (it.hasNext()) {
            BuoyObservation obs = it.next();
            if (obs.getWaveHeight() == null || obs.getDominantPeriod() == null || obs.getAveragePeriod() == null) {
                it.remove();
            }
        }
    }

    private static List<NotificationGroup> convert(List<NotificationPart> nps) {
        Map<String, NotificationGroup> groups = new HashMap<>();
        for (NotificationPart np : nps) {
            for (BuoyRule rule : np.rules) {
                NotificationGroup group = groups.get(rule.getName());
                if (group == null) {
                    group = new NotificationGroup(rule, new ArrayList<BuoyTuple>());
                    groups.put(rule.getName(), group);
                }

                group.tuples.add(np.tuple);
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

    static class NotificationPart {
        final BuoyTuple tuple;
        final List<BuoyRule> rules;

        NotificationPart(BuoyTuple tuple, List<BuoyRule> rules) {
            this.tuple = tuple;
            this.rules = rules;
        }
    }

    static class NotificationGroup {
        final BuoyRule rule;
        final List<BuoyTuple> tuples;

        NotificationGroup(BuoyRule rule, List<BuoyTuple> tuples) {
            this.rule = rule;
            this.tuples = tuples;
        }
    }

    static class BuoyTuple {
        final Buoy buoy;
        final BuoyObservation observation;

        BuoyTuple(Buoy buoy, BuoyObservation observation) {
            this.buoy = buoy;
            this.observation = observation;
        }
    }

    private void sendNotification(List<NotificationGroup> groups) {
        if (groups.size() == 1) {
            NotificationGroup group = groups.get(0);
            if (group.tuples.size() == 1) {
                doSendNotification(group.tuples.get(0), group.rule);
            } else {
                doSendNotification(group);
            }
        } else {
            doSendNotification(groups);
        }
    }

    private void doSendNotification(List<NotificationGroup> groups) {
        List<String> ruleNames = new ArrayList<>();
        for (NotificationGroup group : groups) {
            ruleNames.add(group.rule.getName());
        }

        Collections.sort(ruleNames, String.CASE_INSENSITIVE_ORDER);

        Set<String> buoyNames = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (NotificationGroup group : groups) {
            for (BuoyTuple tuple : group.tuples) {
                buoyNames.add(tuple.buoy.getName());
            }
        }

        NotificationCompat.Builder mBuilder = new NotificationCompat.Builder(context)
                .setColor(Color.BLUE)
                .setSmallIcon(R.drawable.buoy)
                .setContentTitle(groups.size() + " new buoy alerts")
                .setContentText(TextUtils.join(", ", ruleNames))
                .setSubText(TextUtils.join(", ", buoyNames))
                .setSound(sound)
                .setVibrate(VIBRATE_PATTERN)
                .setContentIntent(alertFragmentPendingIntent());

        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        notificationManager.notify(ruleNames.hashCode(), mBuilder.build());

        logger.info("sent buoy notification with " + groups.size() + " alerts");
    }

    private void doSendNotification(NotificationGroup group) {
        BuoyRule rule = group.rule;

        List<String> buoyNames = new ArrayList<>();
        for (BuoyTuple tuple : group.tuples) {
            buoyNames.add(tuple.buoy.getName());
        }

        Collections.sort(buoyNames, String.CASE_INSENSITIVE_ORDER);

        NotificationCompat.Builder mBuilder = new NotificationCompat.Builder(context)
                .setColor(Color.BLUE)
                .setSmallIcon(R.drawable.buoy)
                .setContentTitle(rule.getName())
                .setContentText(TextUtils.join(", ", buoyNames))
                .setSound(sound)
                .setVibrate(VIBRATE_PATTERN)
                .setContentIntent(alertFragmentPendingIntent());

        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        notificationManager.notify(group.rule.getName().hashCode(), mBuilder.build());

        logger.info("sent [" + rule.getName() + "] buoy notification");
    }

    private void doSendNotification(BuoyTuple tuple, BuoyRule rule) {
        String text = String.format(TEMPLATE_DESC_WAVE_HEIGHT,
                tuple.observation.getWaveHeight(),
                tuple.observation.getDominantPeriod(),
                format(tuple.observation.getTime()));

        NotificationCompat.Builder mBuilder = new NotificationCompat.Builder(context)
                .setColor(Color.BLUE)
                .setSmallIcon(R.drawable.buoy)
                .setContentTitle(rule.getName())
                .setContentText(tuple.buoy.getName())
                .setSubText(text)
                .setSound(sound)
                .setVibrate(VIBRATE_PATTERN)
                .setContentIntent(buoyActivityPendingIntent(tuple.buoy));

        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        notificationManager.notify(rule.getName().hashCode(), mBuilder.build());

        logger.info("sent [" + rule.getName() + "] buoy notification");
    }

    private PendingIntent buoyActivityPendingIntent(Buoy buoy) {
        Intent parentIntent = new Intent(context, DrawerMainActivity.class);
        Intent resultIntent = new Intent(context, BuoyActivity.class);
        resultIntent.putExtra(EXTRA_BUOY, buoy);
        TaskStackBuilder stackBuilder = TaskStackBuilder.create(context);
        stackBuilder.addNextIntent(parentIntent);
        stackBuilder.addNextIntent(resultIntent);
        return stackBuilder.getPendingIntent(REQUEST_CODE_PENDING_INTENT, PendingIntent.FLAG_CANCEL_CURRENT);
    }

    private PendingIntent alertFragmentPendingIntent() {
        Intent intent = new Intent(context, DrawerMainActivity.class);
        intent.putExtra(EXTRA_TYPE, TYPE_ALERT);
        TaskStackBuilder stackBuilder = TaskStackBuilder.create(context);
        stackBuilder.addNextIntent(intent);
        return stackBuilder.getPendingIntent(REQUEST_CODE_PENDING_INTENT, PendingIntent.FLAG_CANCEL_CURRENT);
    }

    private static synchronized String format(long time) {
        return DATE_FORMAT.format(new Date(time));
    }
}
