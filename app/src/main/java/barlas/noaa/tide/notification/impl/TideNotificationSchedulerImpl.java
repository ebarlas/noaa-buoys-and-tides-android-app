package barlas.noaa.tide.notification.impl;

import android.support.annotation.NonNull;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

import barlas.noaa.tide.Tide;
import barlas.noaa.tide.TideStation;
import barlas.noaa.tide.TideStations;
import barlas.noaa.tide.db.TideConfiguration;
import barlas.noaa.tide.db.TideDb;
import barlas.noaa.tide.db.TideRule;
import barlas.noaa.tide.notification.TideNotificationManager;
import barlas.noaa.tide.notification.TideNotificationScheduler;

public class TideNotificationSchedulerImpl implements TideNotificationScheduler {

    @NonNull
    private final TideDb tideDb;
    @NonNull
    private final TideNotificationManager notificationManager;

    public TideNotificationSchedulerImpl(@NonNull TideDb tideDb, @NonNull TideNotificationManager notificationManager) {
        this.tideDb = tideDb;
        this.notificationManager = notificationManager;
    }

    @Override
    public void scheduleNotifications() {
        // get all rules
        Collection<TideRule> rules = tideDb.getRules(true).values();

        // set for tracking notification-stations
        Set<String> ids = new HashSet<>();

        // schedule notifications, if needed
        for (TideConfiguration config : tideDb.getConfigurations(true)) {
            TideStation station = TideStations.getTideStation(config.getId());
            if (station == null) {
                throw new IllegalStateException("station not found in repository [" + config.getId() + "]");
            }

            TideTuple tt = findTideTuple(config.getId(), rules);
            if (tt != null) {
                notificationManager.scheduleNotification(station, tt.tide, tt.rule);
                ids.add(station.getId());
            }
        }

        // cancel notifications for all other stations!
        for (TideStation station : TideStations.getTideStations()) {
            if (!ids.contains(station.getId())) {
                notificationManager.cancelNotifications(station);
            }
        }
    }

    private TideTuple findTideTuple(String stationId, Collection<TideRule> allRules) {
        Tide tide = tideDb.getNextTide(stationId, System.currentTimeMillis());
        if (tide == null) {
            return null;
        }

        for (TideRule rule : allRules) {
            if (rule.getStationIds().contains(stationId) && ((rule.isHighTide() && tide.isHigh()) || (rule.isLowTide() && !tide.isHigh()))) {
                return new TideTuple(tide, rule);
            }
        }

        return null;
    }

    private static class TideTuple {
        final Tide tide;
        final TideRule rule;

        TideTuple(Tide tide, TideRule rule) {
            this.tide = tide;
            this.rule = rule;
        }
    }

}
