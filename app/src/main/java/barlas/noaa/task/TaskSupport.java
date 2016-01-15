package barlas.noaa.task;

import android.content.Context;
import android.content.SharedPreferences;
import android.support.annotation.NonNull;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import barlas.noaa.logger.Logger;

public abstract class TaskSupport implements Runnable, Task {

    /**
     * Preference bundle name for buoy collection time.
     */
    private static final String PREFERENCES_PREFIX = "barlas.noaa.task.";

    /**
     * Minimum time between data-collections per station.
     */
    private static final long MIN_COLLECTION_PERIOD = TimeUnit.MINUTES.toMillis(1);

    /**
     * Context for accessing {@link SharedPreferences}.
     */
    @NonNull
    private final Context context;

    @NonNull
    private final Logger logger;

    @NonNull
    private final String preferencesName;

    @NonNull
    private final String type;

    /**
     * Single-thread executor service, for servicing async query methods.
     */
    @NonNull
    private final ExecutorService executor;

    @NonNull
    private final Set<TaskListener> listeners;

    public TaskSupport(@NonNull Context context, @NonNull Logger logger, @NonNull String type) {
        this.context = context;
        this.logger = logger;
        this.type = type;
        this.preferencesName = PREFERENCES_PREFIX + type;
        this.executor = Executors.newSingleThreadExecutor();
        this.listeners = new CopyOnWriteArraySet<>();
    }

    @NonNull
    @Override
    public Future<?> start() {
        return executor.submit(this);
    }

    @Override
    public void register(@NonNull TaskListener listener) {
        listeners.add(listener);
    }

    @Override
    public void unregister(@NonNull TaskListener listener) {
        listeners.remove(listener);
    }

    @Override
    public void run() {
        try {
            logger.info("starting " + type + " task");
            notifyStarted();
            execute();
            logger.info("completed " + type + " task");
            notifyCompleted();
        } catch (Exception e) {
            logger.error("error occurred executing " + type + " task", e);
            notifyError();
        }
    }

    protected abstract void execute() throws IOException;

    private void notifyStarted() {
        try {
            for (TaskListener listener : listeners) {
                listener.onStart();
            }
        } catch (Exception e) {
            logger.error("unexpected error calling listener", e);
        }
    }

    private void notifyCompleted() {
        try {
            for (TaskListener listener : listeners) {
                listener.onComplete();
            }
        } catch (Exception e) {
            logger.error("unexpected error calling listener", e);
        }
    }

    private void notifyError() {
        try {
            for (TaskListener listener : listeners) {
                listener.onError();
            }
        } catch (Exception e) {
            logger.error("unexpected error calling listener", e);
        }
    }

    protected void notifyProgress(String stationId) {
        try {
            for (TaskListener listener : listeners) {
                listener.onProgress(stationId);
            }
        } catch (Exception e) {
            logger.error("unexpected error calling listener", e);
        }
    }

    protected boolean ready(@NonNull String stationId) {
        SharedPreferences preferences = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE);
        long time = preferences.getLong(stationId, 0);
        long now = System.currentTimeMillis();
        long elapsed = now - time;

        if (elapsed >= MIN_COLLECTION_PERIOD) {
            SharedPreferences.Editor editor = preferences.edit();
            editor.putLong(stationId, now);
            editor.apply();
            return true;
        }

        return false;
    }

}
