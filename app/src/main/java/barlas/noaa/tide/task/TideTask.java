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

    public TideTask(@NonNull Context context, @NonNull Logger logger, @NonNull TideDb db, @NonNull TideClient client) {
        super(context, "tide");
        this.logger = logger;
        this.db = db;
        this.client = client;
    }

    @Override
    public void run() {
        try {
            logger.info("starting tide task");

            List<TideConfiguration> stations = db.getConfigurations(true);

            boolean notify = false;
            for (TideConfiguration station : stations) {
                notify |= update(station);
            }

            if (notify) {
                notifyObservers();
            }

            logger.info("completed tide task");
        } catch (Exception e) {
            logger.error("error occurred executing tide task", e);
        }
    }

    private boolean update(TideConfiguration config) throws IOException {
        TideStation station = TideStations.find(config.getId());
        if (station == null) {
            throw new IllegalStateException("station not found in repository: " + config.getId());
        }

        Tide tide = db.getLastTide(config.getId());
        long now = System.currentTimeMillis();

        // only proceed if within renew window
        if (tide != null && tide.getTime() > now + RENEW_WINDOW) {
            logger.info("last tide prediction for " + config.getId() + " is not sufficiently old");
            return false;
        }

        // verify sufficient time has elapsed since last data-collection
        if (!ready(config.getId())) {
            logger.info("insufficient time since previous collection for " + config.getId());
            return false;
        }

        // query tide predictions
        List<Tide> tides = client.query(station.getReferenceId(), now - LOOK_BACK, now + LOOK_FORWARD);
        logger.info("downloaded " + tides.size() + " tide predictions for " + config.getId());

        // replace data set for tide station
        List<Tide> applied = station.apply(tides);
        db.setTides(config.getId(), applied);
        logger.info("stored tide predictions for " + config.getId());

        return true;
    }

}
