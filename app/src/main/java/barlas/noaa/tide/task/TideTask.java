package barlas.noaa.tide.task;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.support.annotation.NonNull;

import java.io.IOException;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

import barlas.noaa.logger.Logger;
import barlas.noaa.task.TaskSupport;
import barlas.noaa.tide.Tide;
import barlas.noaa.tide.TideStation;
import barlas.noaa.tide.TideStations;
import barlas.noaa.tide.client.TideClient;
import barlas.noaa.tide.db.TideConfiguration;
import barlas.noaa.tide.db.TideDb;
import barlas.noaa.tide.db.TideRule;

public class TideTask extends TaskSupport {

    private static final String EXTRA_STATION = "station";
    private static final String EXTRA_TIDE = "tide";
    private static final String EXTRA_RULE = "rule";

    /**
     * {@link Tide} data query look back window.
     */
    private static final long LOOK_BACK = TimeUnit.DAYS.toMillis(1);

    /**
     * {@link Tide} data query look forward window.
     */
    private static final long LOOK_FORWARD = TimeUnit.DAYS.toMillis(30);

    /**
     * {@link Tide} data reneq range.
     */
    private static final long RENEW_WINDOW = TimeUnit.DAYS.toMillis(20);

    @NonNull
    private final Logger logger;
    @NonNull
    private final TideDb db;
    @NonNull
    private final TideClient client;

    public TideTask(@NonNull Context context, @NonNull Logger logger, @NonNull TideDb db, @NonNull TideClient client) {
        super(context, logger, "tide");
        this.logger = logger;
        this.db = db;
        this.client = client;
    }

    @Override
    protected void execute() throws IOException {
        Collection<TideRule> rules = db.getRules(true).values();

        for (TideConfiguration config : db.getConfigurations(true)) {
            TideStation station = TideStations.getTideStation(config.getId());
            if (station == null) {
                throw new IllegalStateException("station not found in repository [" + config.getId() + "]");
            }

            update(station);

            TideTuple tt = findTideTuple(station, rules);
            if (tt == null) {
                cancelAlarm(station);
            } else {
                scheduleAlarm(station, tt.tide, tt.rule);
            }
        }
    }

    private void update(TideStation station) throws IOException {
        Tide tide = db.getLastTide(station.getId());
        long now = System.currentTimeMillis();

        // only proceed if within renew window
        if (tide != null && tide.getTime() > now + RENEW_WINDOW) {
            logger.info("last tide prediction for [" + station + "] is not sufficiently old");
            return;
        }

        // verify sufficient time has elapsed since last data-collection
        if (!ready(station.getId())) {
            logger.info("insufficient time since previous collection for [" + station + "]");
            return;
        }

        // query tide predictions
        List<Tide> tides = client.query(station.getReferenceId(), now - LOOK_BACK, now + LOOK_FORWARD);
        logger.info("downloaded [" + tides.size() + "] tide predictions for [" + station + "]");

        // replace data set for tide station
        List<Tide> applied = station.apply(tides);
        db.setTides(station.getId(), applied);
        logger.info("stored tide predictions for [" + station + "]");
        notifyProgress(station.getId());
    }

    private TideTuple findTideTuple(TideStation station, Collection<TideRule> allRules) {
        Tide tide = db.getNextTide(station.getId(), System.currentTimeMillis());
        if (tide == null) {
            return null;
        }

        for (TideRule rule : allRules) {
            if (rule.getStationIds().contains(station.getId()) && ((rule.isHighTide() && tide.isHigh()) || (rule.isLowTide() && !tide.isHigh()))) {
                return new TideTuple(tide, rule);
            }
        }

        return null;
    }

    private void scheduleAlarm(TideStation station, Tide tide, TideRule rule) {
        AlarmManager alarmMgr = (AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
        Intent alarmIntent = new Intent(context, TideNotificationPublisher.class);
        alarmIntent.putExtra(EXTRA_STATION, station);
        alarmIntent.putExtra(EXTRA_TIDE, tide);
        alarmIntent.putExtra(EXTRA_RULE, rule);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, station.hashCode(), alarmIntent, PendingIntent.FLAG_UPDATE_CURRENT);
        alarmMgr.set(AlarmManager.RTC, tide.getTime(), pendingIntent);
//        alarmMgr.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, 0, pendingIntent);
        logger.info("scheduled [" + station + "] tide notification at [" + new Date(tide.getTime()) + "]");
    }

    private void cancelAlarm(TideStation station) {
        Intent alarmIntent = new Intent(context, TideNotificationPublisher.class);
        if (isScheduled(station, alarmIntent)) {
            AlarmManager alarmMgr = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            PendingIntent pendingIntent = PendingIntent.getBroadcast(context, station.hashCode(), alarmIntent, 0);
            alarmMgr.cancel(pendingIntent);
            logger.info("cancelled [" + station + "] tide notification");
        }
    }

    private boolean isScheduled(TideStation station, Intent alarmIntent) {
        return PendingIntent.getBroadcast(context, station.hashCode(), alarmIntent, PendingIntent.FLAG_NO_CREATE) != null;
    }

    static class TideTuple {
        final Tide tide;
        final TideRule rule;

        TideTuple(Tide tide, TideRule rule) {
            this.tide = tide;
            this.rule = rule;
        }
    }

}
