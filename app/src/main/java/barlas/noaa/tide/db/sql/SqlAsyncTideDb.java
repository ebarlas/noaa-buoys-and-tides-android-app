package barlas.noaa.tide.db.sql;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import barlas.noaa.function.Callback;
import barlas.noaa.function.CallbackRunnable;
import barlas.noaa.function.CallbackSupplier;
import barlas.noaa.function.Supplier;
import barlas.noaa.tide.Tide;
import barlas.noaa.tide.db.AsyncTideDb;
import barlas.noaa.tide.db.TideConfiguration;
import barlas.noaa.tide.db.TideDb;

public class SqlAsyncTideDb extends SqlTideDb implements TideDb, AsyncTideDb {

    @NonNull
    private final ExecutorService executorService;

    public SqlAsyncTideDb(SqlTideDbHelper dbHelper) {
        super(dbHelper);
        executorService = Executors.newSingleThreadExecutor();
    }

    @NonNull
    @Override
    public Future<?> getConfigurations(final boolean enabled, @NonNull Callback<List<TideConfiguration>> callback) {
        return executorService.submit(new CallbackSupplier<>(new Supplier<List<TideConfiguration>>() {
            @Override
            public List<TideConfiguration> get() {
                return getConfigurations(enabled);
            }
        }, callback));
    }

    @NonNull
    @Override
    public Future<?> updateConfiguration(@NonNull final TideConfiguration configuration, @NonNull Callback<Void> callback) {
        return executorService.submit(new CallbackRunnable(new Runnable() {
            @Override
            public void run() {
                updateConfiguration(configuration);
            }
        }, callback));
    }

    @NonNull
    @Override
    public Future<?> updateConfiguration(@NonNull final String stationId, final boolean enabled, @NonNull Callback<Void> callback) {
        return executorService.submit(new CallbackRunnable(new Runnable() {
            @Override
            public void run() {
                updateConfiguration(stationId, enabled);
            }
        }, callback));
    }

    @NonNull
    @Override
    public Future<?> getTides(@NonNull final String stationId, final long from, final long to, @NonNull Callback<List<Tide>> callback) {
        return executorService.submit(new CallbackSupplier<>(new Supplier<List<Tide>>() {
            @Override
            public List<Tide> get() {
                return getTides(stationId, from, to);
            }
        }, callback));
    }

    @NonNull
    @Override
    public Future<?> getTides(@NonNull final String stationId, final long time, @NonNull Callback<List<Tide>> callback) {
        return executorService.submit(new CallbackSupplier<>(new Supplier<List<Tide>>() {
            @Override
            public List<Tide> get() {
                return getTides(stationId, time);
            }
        }, callback));
    }

    @Nullable
    @Override
    public Future<?> getPreviousTide(@NonNull final String stationId, final long time, @NonNull Callback<Tide> callback) {
        return executorService.submit(new CallbackSupplier<>(new Supplier<Tide>() {
            @Override
            public Tide get() {
                return getPreviousTide(stationId, time);
            }
        }, callback));
    }
}
