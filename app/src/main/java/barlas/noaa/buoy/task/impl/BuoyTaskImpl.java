package barlas.noaa.buoy.task.impl;

import android.content.Context;
import android.content.SharedPreferences;
import android.support.annotation.NonNull;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyCallback;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.client.BuoyClient;
import barlas.noaa.buoy.db.BuoyDb;
import barlas.noaa.buoy.task.BuoyObservable;
import barlas.noaa.buoy.task.BuoyTask;
import barlas.noaa.buoy.repository.BuoyRepository;
import barlas.noaa.logger.Logger;

public class BuoyTaskImpl implements BuoyTask, BuoyObservable, Runnable {

    /**
     * Preference bundle name for buoy enabled status.
     */
    private static final String PREFERENCES_ENABLED = "barlas.noaa.BuoyTaskEnabled";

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
    private final Context context;

    private final Logger logger;
    private final BuoyRepository repository;
    private final BuoyDb db;
    private final BuoyClient client;

    /**
     * Single-thread executor service, for servicing async query methods.
     */
    private final ExecutorService executor;

    private final List<BuoyCallback> callbacks;

    public BuoyTaskImpl(Context context, Logger logger, BuoyRepository repository, BuoyDb db, BuoyClient client) {
        this.context = context;
        this.logger = logger;
        this.repository = repository;
        this.db = db;
        this.client = client;
        executor = Executors.newSingleThreadExecutor();
        callbacks = new CopyOnWriteArrayList<>();
    }

    @Override
    public void register(@NonNull BuoyCallback callback) {
        callbacks.add(callback);
    }

    @Override
    public void unregister(@NonNull BuoyCallback callback) {
        callbacks.remove(callback);
    }

    @Override
    public void enable(@NonNull Buoy buoy) {
        SharedPreferences.Editor editor = editor(PREFERENCES_ENABLED);
        editor.putBoolean(buoy.getId(), true);
        editor.apply();
    }

    @Override
    public void disable(@NonNull Buoy buoy) {
        SharedPreferences.Editor editor = editor(PREFERENCES_ENABLED);
        editor.remove(buoy.getId());
        editor.apply();
    }

    private boolean enabled(Buoy buoy) {
        return preferences(PREFERENCES_ENABLED).getBoolean(buoy.getId(), false);
    }

    private SharedPreferences.Editor editor(String name) {
        return preferences(name).edit();
    }

    private SharedPreferences preferences(String name) {
        return context.getSharedPreferences(name, Context.MODE_PRIVATE);
    }

    @Override
    public Future<?> start() {
        return executor.submit(this);
    }

    @Override
    public void run() {
        try {
            List<Buoy> buoys = repository.getBuoys();
            logger.info("starting buoy task for " + buoys);

            for (Buoy buoy : buoys) {
                update(buoy);
            }

            logger.info("completed buoy task");
        } catch (Exception e) {
            logger.error("error occurred executing buoy task", e);
        }
    }

    private void update(Buoy buoy) throws IOException {
        // verify data-collection enabled for buoy
        if (!enabled(buoy)) {
            logger.info("data collection disabled for " + buoy);
            return;
        }

        // verify that most recent observation is sufficiently old
        BuoyObservation mostRecent = db.getMostRecent(buoy);
        if (mostRecent != null && System.currentTimeMillis() - mostRecent.getTime() < OBSERVATION_INTERVAL) {
            logger.info("most recent observation for " + buoy + " is not sufficiently old");
            return;
        }

        // verify sufficient time has elapsed since last data-collection
        if (!ready(buoy)) {
            logger.info("insufficient time since previous collection for " + buoy);
            return;
        }

        // notify observers about new data
        List<BuoyObservation> observations = client.getFortyFiveDay(buoy);
        logger.info("downloaded " + observations.size() + " observations for " + buoy);

        if (mostRecent == null || mostRecent.getTime() != observations.get(0).getTime()) {
            for (BuoyCallback callback : callbacks) {
                callback.accept(buoy, observations);
            }
        }

        // replace data set for buoy
        db.set(buoy, observations);
    }

    private boolean ready(Buoy buoy) {
        SharedPreferences preferences = preferences(PREFERENCES_TIME);
        long time = preferences.getLong(buoy.getId(), 0);
        long now = System.currentTimeMillis();
        long elapsed = now - time;

        if (elapsed >= MIN_COLLECTION_PERIOD) {
            SharedPreferences.Editor editor = preferences.edit();
            editor.putLong(buoy.getId(), now);
            editor.apply();
            return true;
        }

        return false;
    }
}
