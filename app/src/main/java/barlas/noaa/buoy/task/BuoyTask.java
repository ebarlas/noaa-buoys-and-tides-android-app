package barlas.noaa.buoy.task;

import android.content.Context;
import android.support.annotation.NonNull;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeUnit;

import barlas.noaa.buoy.BuoyConfiguration;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.BuoyRule;
import barlas.noaa.buoy.client.BuoyClient;
import barlas.noaa.buoy.db.BuoyDb;
import barlas.noaa.logger.Logger;
import barlas.noaa.task.TaskSupport;

public class BuoyTask extends TaskSupport {

    /**
     * {@link BuoyObservation} data interval.  New observations are produced at this frequency,
     */
    private static final long OBSERVATION_INTERVAL = TimeUnit.HOURS.toMillis(1);

    @NonNull
    private final Logger logger;
    @NonNull
    private final BuoyDb db;
    @NonNull
    private final BuoyClient client;

    public BuoyTask(@NonNull Context context, @NonNull Logger logger, @NonNull BuoyDb db, @NonNull BuoyClient client) {
        super(context, "buoy");
        this.logger = logger;
        this.db = db;
        this.client = client;
    }

    @Override
    public void run() {
        try {
            logger.info("starting buoy task");

            List<BuoyRule> rules = db.getRules(true);
            List<BuoyConfiguration> buoys = db.getConfigurations(true);

            boolean notify = false;
            for (BuoyConfiguration buoy : buoys) {
                notify |= update(buoy.getId(), filterRules(rules, buoy.getId()));
            }

            if (notify) {
                notifyObservers();
            }

            logger.info("completed buoy task");
        } catch (Exception e) {
            logger.error("error occurred executing buoy task", e);
        }
    }

    private static List<BuoyRule> filterRules(List<BuoyRule> rules, String buoyId) {
        List<BuoyRule> filtered = new ArrayList<>();
        for (BuoyRule rule : rules) {
            if (rule.getBuoyIds().contains(buoyId)) {
                filtered.add(rule);
            }
        }
        return filtered;
    }

    private boolean update(String buoyId, List<BuoyRule> rules) throws IOException {
        // verify that most recent observation is sufficiently old
        BuoyObservation mostRecent = db.getObservation(buoyId);
        if (mostRecent != null && System.currentTimeMillis() - mostRecent.getTime() < OBSERVATION_INTERVAL) {
            logger.info("most recent observation for " + buoyId + " is not sufficiently old");
            return false;
        }

        // verify sufficient time has elapsed since last data-collection
        if (!ready(buoyId)) {
            logger.info("insufficient time since previous collection for " + buoyId);
            return false;
        }

        // download buoy observations
        List<BuoyObservation> observations = client.getFortyFiveDay(buoyId);
        logger.info("downloaded " + observations.size() + " observations for " + buoyId);

        // remove observations without wave metrics (wind-only, for example)
        filterObservationsWithoutWaveMetrics(observations);

        // no change in observation data
        if (mostRecent != null && mostRecent.getTime() == observations.get(0).getTime()) {
            return false;
        }

        // replace data set for buoy
        db.setObservations(buoyId, observations);
        logger.info("stored observations for " + buoyId);

        for (BuoyRule rule : rules) {
            if (rule.evaluate(observations)) {
                logger.info("rule " + rule.getName() + " evaluated to true");
            }
        }

        return true;
    }

    private void filterObservationsWithoutWaveMetrics(List<BuoyObservation> observations) {
        Iterator<BuoyObservation> it = observations.iterator();
        while (it.hasNext()) {
            BuoyObservation obs = it.next();
            if (obs.getWaveHeight() == null || obs.getDominantPeriod() == null || obs.getAveragePeriod() == null) {
                it.remove();
            }
        }
    }
}
