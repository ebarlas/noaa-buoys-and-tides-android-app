package barlas.noaa.task;

import android.content.Context;
import android.content.SharedPreferences;
import android.support.annotation.NonNull;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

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
    private final String preferencesName;

    /**
     * Single-thread executor service, for servicing async query methods.
     */
    @NonNull
    private final ExecutorService executor;

    @NonNull
    private final Set<Runnable> observers;

    public TaskSupport(@NonNull Context context, @NonNull String type) {
        this.context = context;
        this.preferencesName = PREFERENCES_PREFIX + type;
        this.executor = Executors.newSingleThreadExecutor();
        this.observers = new CopyOnWriteArraySet<>();
    }

    @NonNull
    @Override
    public Future<?> start() {
        return executor.submit(this);
    }

    @NonNull
    @Override
    public Future<?> start(@NonNull final Runnable runnable) {
        return executor.submit(new Runnable() {
            @Override
            public void run() {
                try {
                    TaskSupport.this.run();
                } finally {
                    runnable.run();
                }
            }
        });
    }

    @Override
    public void register(@NonNull Runnable observer) {
        observers.add(observer);
    }

    @Override
    public void unregister(@NonNull Runnable observer) {
        observers.remove(observer);
    }

    protected void notifyObservers() {
        for (Runnable observer : observers) {
            observer.run();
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
