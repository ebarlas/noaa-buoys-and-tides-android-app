package barlas.noaa.buoy.task;

import android.content.Context;
import android.support.annotation.NonNull;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeUnit;

import barlas.noaa.buoy.notification.BuoyNotificationManager;
import barlas.noaa.buoy.notification.BuoyNotificationUnit;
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

    /**
     * {@link BuoyObservation} data interval.  New observations are produced at this frequency,
     */
    private static final long OBSERVATION_INTERVAL = TimeUnit.HOURS.toMillis(1);

    @NonNull
    private final BuoyDb db;
    @NonNull
    private final BuoyClient client;
    @NonNull
    private final BuoyNotificationManager notificationManager;

    public BuoyTask(@NonNull Context context, @NonNull Logger logger, @NonNull BuoyDb db, @NonNull BuoyClient client, @NonNull BuoyNotificationManager notificationManager) {
        super(context, logger, "buoy");
        this.db = db;
        this.client = client;
        this.notificationManager = notificationManager;
    }

    @Override
    protected void execute() throws IOException {
        Collection<BuoyRule> rules = db.getRules(true).values();
        List<BuoyConfiguration> buoys = db.getConfigurations(true);

        List<BuoyNotificationUnit> bnus = new ArrayList<>();
        for (BuoyConfiguration buoy : buoys) {
            BuoyNotificationUnit bnu = update(buoy.getId(), filterRules(rules, buoy.getId()));
            if (bnu != null) {
                bnus.add(bnu);
            }
        }

        if (!bnus.isEmpty()) {
            notificationManager.sendNotification(bnus);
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

    private BuoyNotificationUnit update(String buoyId, List<BuoyRule> rules) throws IOException {
        Buoy buoy = Buoys.getBuoy(buoyId);
        if (buoy == null) {
            throw new IllegalStateException("buoy " + buoyId + " not found");
        }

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
        String lastModified = mostRecent == null ? null : getLastModified(buoyId);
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

        return list.isEmpty() ? null : new BuoyNotificationUnit(buoy, observations.get(0), list);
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

}
