package barlas.noaa.buoy.db.sql;

import android.support.annotation.NonNull;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import barlas.noaa.buoy.BuoyConfiguration;
import barlas.noaa.buoy.BuoyExpression;
import barlas.noaa.buoy.db.AsyncBuoyDb;
import barlas.noaa.buoy.db.BuoyDb;
import barlas.noaa.function.Callback;
import barlas.noaa.function.Supplier;

public class SqlAsyncBuoyDb extends SqlBuoyDb implements BuoyDb, AsyncBuoyDb {

    @NonNull
    private final ExecutorService executorService;

    public SqlAsyncBuoyDb(SqlBuoyDbHelper dbHelper) {
        super(dbHelper);
        executorService = Executors.newSingleThreadExecutor();
    }

    @NonNull
    @Override
    public Future<?> updateConfiguration(@NonNull final BuoyConfiguration configuration, @NonNull Callback<Void> callback) {
        return executorService.submit(new CallbackRunnable(new Runnable() {
            @Override
            public void run() {
                updateConfiguration(configuration);
            }
        }, callback));
    }

    @NonNull
    @Override
    public Future<?> createRule(@NonNull final String name, @NonNull Callback<Long> callback) {
        return executorService.submit(new CallbackSupplier<>(new Supplier<Long>() {
            @Override
            public Long get() {
                return createRule(name);
            }
        }, callback));
    }

    @NonNull
    @Override
    public Future<?> updateRule(final long ruleId, @NonNull final Set<String> buoyIds, @NonNull Callback<Void> callback) {
        return executorService.submit(new CallbackRunnable(new Runnable() {
            @Override
            public void run() {
                updateRule(ruleId, buoyIds);
            }
        }, callback));
    }

    @NonNull
    @Override
    public Future<?> updateRule(final long ruleId, @NonNull final List<BuoyExpression> expressions, @NonNull Callback<Void> callback) {
        return executorService.submit(new CallbackRunnable(new Runnable() {
            @Override
            public void run() {
                updateRule(ruleId, expressions);
            }
        }, callback));
    }

    static class CallbackRunnable implements Runnable {
        final Runnable runnable;
        final Callback<Void> callback;

        CallbackRunnable(Runnable runnable, Callback<Void> callback) {
            this.runnable = runnable;
            this.callback = callback;
        }

        @Override
        public void run() {
            try {
                runnable.run();
                callback.onSuccess(null);
            } catch (Throwable t) {
                callback.onError(t);
            }
        }
    }

    static class CallbackSupplier<T> implements Runnable {
        final Supplier<T> supplier;
        final Callback<T> callback;

        CallbackSupplier(Supplier<T> supplier, Callback<T> callback) {
            this.supplier = supplier;
            this.callback = callback;
        }

        @Override
        public void run() {
            try {
                T val = supplier.get();
                callback.onSuccess(val);
            } catch (Throwable t) {
                callback.onError(t);
            }
        }
    }

}
