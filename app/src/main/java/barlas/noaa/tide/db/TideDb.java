package barlas.noaa.tide.db;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.annotation.WorkerThread;

import java.util.List;
import java.util.Map;

import barlas.noaa.tide.Tide;

@WorkerThread
public interface TideDb {

    /**
     * Get list of all {@link TideConfiguration}.
     */
    @NonNull
    List<TideConfiguration> getConfigurations();

    /**
     * Get list of {@link TideConfiguration} in the desired enabled state.
     */
    @NonNull
    List<TideConfiguration> getConfigurations(boolean enabled);

    /**
     * Get {@link TideConfiguration} by buoy ID.
     */
    @NonNull
    TideConfiguration getConfiguration(@NonNull String buoyId);

    /**
     * Update {@link TideConfiguration}.
     */
    void updateConfiguration(@NonNull TideConfiguration configuration);

    /**
     * Update {@link TideConfiguration}.
     */
    void updateConfiguration(@NonNull String stationId, boolean enabled);

    /**
     * Get list of all {@link TideRule}.
     */
    @NonNull
    Map<Long, TideRule> getRules();

    /**
     * Get list of all {@link TideRule}.
     */
    @NonNull
    Map<Long, TideRule> getRules(boolean enabled);

    /**
     * Get {@link TideRule} by ID.
     */
    @NonNull
    TideRule getRule(long ruleId);

    /**
     * Create new {@link TideRule}.
     */
    long createRule(@NonNull TideRule rule);

    /**
     * Update {@link TideRule}.
     */
    void updateRule(long ruleId, @NonNull TideRule rule);

    /**
     * Update {@link TideRule} enabled state.
     */
    void updateRule(long ruleId, boolean enabled);

    /**
     * Delete {@link TideRule}.
     */
    void deleteRule(long ruleId);

    /**
     * Replace existing {@link Tide} records with argument.
     */
    void setTides(@NonNull String stationId, @NonNull List<Tide> tides);

    /**
     * Get list tides during time period.  Returned {@link Tide} list in
     * descending order, with later tides occurring first.
     */
    @NonNull
    List<Tide> getTides(@NonNull String stationId, long from, long to);

    /**
     * Get previous and next tides given time.  Returned {@link Tide} list in
     * ascending order, with previous tide occurring first.
     */
    @NonNull
    List<Tide> getTides(@NonNull String stationId, long time);

    /**
     * Get previous and next tides given time.  Returned {@link Tide} list in
     * ascending order, with previous tide occurring first.
     */
    @NonNull
    List<Tide> getTides(@NonNull String stationId, long time, int count);

    /**
     * Get latest {@link Tide} given a station ID.
     */
    @Nullable
    Tide getLastTide(@NonNull String stationId);

    /**
     * Get next {@link Tide} given a station ID and a reference time.
     */
    @Nullable
    Tide getNextTide(@NonNull String stationId, long time);

    /**
     * Get next {@link Tide} given a station ID and a reference time.
     */
    @NonNull
    List<Tide> getNextTides(@NonNull String stationId, long time, int count);

    /**
     * Get previous {@link Tide} given a station ID and a reference time.
     */
    @Nullable
    Tide getPreviousTide(@NonNull String stationId, long time);

    /**
     * Get previous {@link Tide} given a station ID and a reference time.
     */
    @NonNull
    List<Tide> getPreviousTides(@NonNull String stationId, long time, int count);
}
