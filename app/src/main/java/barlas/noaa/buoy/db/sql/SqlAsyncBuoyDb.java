package barlas.noaa.buoy.db.sql;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.annotation.Size;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import barlas.noaa.buoy.BuoyConfiguration;
import barlas.noaa.buoy.BuoyExpression;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.BuoyRule;
import barlas.noaa.buoy.db.AsyncBuoyDb;
import barlas.noaa.buoy.db.BuoyDb;
import barlas.noaa.function.Callback;
import barlas.noaa.function.CallbackRunnable;
import barlas.noaa.function.CallbackSupplier;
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
    public Future<?> getConfigurations(final boolean enabled, @NonNull Callback<List<BuoyConfiguration>> callback) {
        return executorService.submit(new CallbackSupplier<>(new Supplier<List<BuoyConfiguration>>() {
            @Override
            public List<BuoyConfiguration> get() {
                return getConfigurations(enabled);
            }
        }, callback));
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
    public Future<?> getRules(@NonNull Callback<Map<Long, BuoyRule>> callback) {
        return executorService.submit(new CallbackSupplier<>(new Supplier<Map<Long, BuoyRule>>() {
            @Override
            public Map<Long, BuoyRule> get() {
                return getRules();
            }
        }, callback));
    }

    @NonNull
    @Override
    public Future<?> getRule(final long ruleId, @NonNull Callback<BuoyRule> callback) {
        return executorService.submit(new CallbackSupplier<>(new Supplier<BuoyRule>() {
            @Override
            public BuoyRule get() {
                return getRule(ruleId);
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
    public Future<?> createRule(@NonNull final BuoyRule rule, @NonNull Callback<Long> callback) {
        return executorService.submit(new CallbackSupplier<>(new Supplier<Long>() {
            @Override
            public Long get() {
                return createRule(rule);
            }
        }, callback));
    }

    @NonNull
    @Override
    public Future<?> updateRule(final long ruleId, @NonNull final BuoyRule rule, @NonNull Callback<Void> callback) {
        return executorService.submit(new CallbackRunnable(new Runnable() {
            @Override
            public void run() {
                updateRule(ruleId, rule);
            }
        }, callback));
    }

    @NonNull
    @Override
    public Future<?> updateRule(final long ruleId, @NonNull final String name, @NonNull Callback<Void> callback) {
        return executorService.submit(new CallbackRunnable(new Runnable() {
            @Override
            public void run() {
                updateRule(ruleId, name);
            }
        }, callback));
    }

    @NonNull
    @Override
    public Future<?> updateRuleSound(final long ruleId, @Nullable final String sound, @NonNull Callback<Void> callback) {
        return executorService.submit(new CallbackRunnable(new Runnable() {
            @Override
            public void run() {
                updateRuleSound(ruleId, sound);
            }
        }, callback));
    }

    @NonNull
    @Override
    public Future<?> updateRule(final long ruleId, final boolean enabled, @NonNull Callback<Void> callback) {
        return executorService.submit(new CallbackRunnable(new Runnable() {
            @Override
            public void run() {
                updateRule(ruleId, enabled);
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

    @Override
    public Future<?> deleteRule(final long ruleId, @NonNull Callback<Void> callback) {
        return executorService.submit(new CallbackRunnable(new Runnable() {
            @Override
            public void run() {
                deleteRule(ruleId);
            }
        }, callback));
    }

    @NonNull
    @Override
    public Future<?> getObservations(final boolean enabled, @NonNull final Callback<Map<String, BuoyObservation>> callback) {
        return executorService.submit(new CallbackSupplier<>(new Supplier<Map<String, BuoyObservation>>() {
            @Override
            public Map<String, BuoyObservation> get() {
                return getObservations(enabled);
            }
        }, callback));
    }

    @NonNull
    @Override
    public Future<?> getObservations(@NonNull final String buoyId, @Size(min = 1) final int count, @NonNull Callback<List<BuoyObservation>> callback) {
        return executorService.submit(new CallbackSupplier<>(new Supplier<List<BuoyObservation>>() {
            @Override
            public List<BuoyObservation> get() {
                return getObservations(buoyId, count);
            }
        }, callback));
    }

    @NonNull
    @Override
    public Future<?> getObservations(@NonNull final String buoyId, final long time, @NonNull Callback<List<BuoyObservation>> callback) {
        return executorService.submit(new CallbackSupplier<>(new Supplier<List<BuoyObservation>>() {
            @Override
            public List<BuoyObservation> get() {
                return getObservations(buoyId, time);
            }
        }, callback));
    }

    @NonNull
    @Override
    public Future<?> getObservations(@NonNull final String buoyId, final long time, @Size(min = 1) final int count, @NonNull Callback<List<BuoyObservation>> callback) {
        return executorService.submit(new CallbackSupplier<>(new Supplier<List<BuoyObservation>>() {
            @Override
            public List<BuoyObservation> get() {
                return getObservations(buoyId, time, count);
            }
        }, callback));
    }
}
