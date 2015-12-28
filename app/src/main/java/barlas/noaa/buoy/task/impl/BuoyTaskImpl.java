package barlas.noaa.buoy.task.impl;

import android.content.Context;
import android.content.SharedPreferences;
import android.support.annotation.NonNull;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyConfiguration;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.BuoyRule;
import barlas.noaa.buoy.client.BuoyClient;
import barlas.noaa.buoy.db.BuoyDb;
import barlas.noaa.buoy.task.BuoyTask;
import barlas.noaa.logger.Logger;

public class BuoyTaskImpl implements BuoyTask, Runnable {

    /**
     * Preference bundle name for buoy collection time.
     */
    private static final String PREFERENCES_TIME = "barlas.noaa.BuoyCollectionTime";

    /**
     * Minimum time between data-collections per {@link Buoy}.
     */
    private static final long MIN_COLLECTION_PERIOD = TimeUnit.MINUTES.toMillis(1);

    /**
     * {@link BuoyObservation} data interval.  New observations are produced at this frequency,
     */
    private static final long OBSERVATION_INTERVAL = TimeUnit.HOURS.toMillis(1);

    /**
     * Context for accessing {@link SharedPreferences}.
     */
    @NonNull
    private final Context context;

    @NonNull
    private final Logger logger;
    @NonNull
    private final BuoyDb db;
    @NonNull
    private final BuoyClient client;

    /**
     * Single-thread executor service, for servicing async query methods.
     */
    @NonNull
    private final ExecutorService executor;

    public BuoyTaskImpl(@NonNull Context context, @NonNull Logger logger, @NonNull BuoyDb db, @NonNull BuoyClient client) {
        this.context = context;
        this.logger = logger;
        this.db = db;
        this.client = client;
        this.executor = Executors.newSingleThreadExecutor();
    }

    @Override
    public Future<?> start() {
        return executor.submit(this);
    }

    @Override
    public void run() {
        try {
            logger.info("starting buoy task");

            List<BuoyRule> rules = db.getRules(true);
            List<BuoyConfiguration> buoys = db.getConfigurations(true);

            for (BuoyConfiguration buoy : buoys) {
                update(buoy.getId(), filterRules(rules, buoy.getId()));
            }

            logger.info("completed buoy task");
        } catch (Exception e) {
            logger.error("error occurred executing buoy task", e);
        }
    }

    private static List<BuoyRule> filterRules(List<BuoyRule> rules, String buoyId) {
        List<BuoyRule> filtered = new ArrayList<>();
        for (BuoyRule rule : rules) {
            if (rule.getBuoyIds().contains(buoyId)){
                filtered.add(rule);
            }
        }
        return filtered;
    }

    private void update(String buoyId, List<BuoyRule> rules) throws IOException {
        // verify that most recent observation is sufficiently old
        BuoyObservation mostRecent = db.getObservation(buoyId);
        if (mostRecent != null && System.currentTimeMillis() - mostRecent.getTime() < OBSERVATION_INTERVAL) {
            logger.info("most recent observation for " + buoyId + " is not sufficiently old");
            return;
        }

        // verify sufficient time has elapsed since last data-collection
        if (!ready(buoyId)) {
            logger.info("insufficient time since previous collection for " + buoyId);
            return;
        }

        // download buoy observations
        List<BuoyObservation> observations = client.getFortyFiveDay(buoyId);
        logger.info("downloaded " + observations.size() + " observations for " + buoyId);

        // no change in observation data
        if (mostRecent != null && mostRecent.getTime() == observations.get(0).getTime()) {
            return;
        }

        // replace data set for buoy
        db.setObservations(buoyId, observations);
        logger.info("stored observations for " + buoyId);

        for (BuoyRule rule : rules) {
            if (rule.evaluate(observations)) {
                logger.info("rule " + rule.getName() + " evaluated to true");
            }
        }
    }

    private boolean ready(String buoyId) {
        SharedPreferences preferences = context.getSharedPreferences(PREFERENCES_TIME, Context.MODE_PRIVATE);
        long time = preferences.getLong(buoyId, 0);
        long now = System.currentTimeMillis();
        long elapsed = now - time;

        if (elapsed >= MIN_COLLECTION_PERIOD) {
            SharedPreferences.Editor editor = preferences.edit();
            editor.putLong(buoyId, now);
            editor.apply();
            return true;
        }

        return false;
    }
}
