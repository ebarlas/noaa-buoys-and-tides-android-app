package barlas.noaa.tide.task;

import android.content.Context;
import android.support.annotation.NonNull;

import java.io.IOException;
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
import barlas.noaa.tide.notification.TideNotificationScheduler;

public class TideTask extends TaskSupport {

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
    @NonNull
    private final TideNotificationScheduler notificationScheduler;

    public TideTask(@NonNull Context context, @NonNull Logger logger, @NonNull TideDb db, @NonNull TideClient client, @NonNull TideNotificationScheduler notificationScheduler) {
        super(context, logger, "tide");
        this.logger = logger;
        this.db = db;
        this.client = client;
        this.notificationScheduler = notificationScheduler;
    }

    @Override
    protected void execute() throws IOException {
        for (TideConfiguration config : db.getConfigurations(true)) {
            update(config.getId());
        }

        notificationScheduler.scheduleNotifications();
    }

    private void update(String stationId) throws IOException {
        TideStation station = TideStations.getTideStation(stationId);
        if (station == null) {
            throw new IllegalStateException("station not found in repository [" + stationId + "]");
        }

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

}
