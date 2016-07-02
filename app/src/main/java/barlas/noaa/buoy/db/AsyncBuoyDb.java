package barlas.noaa.buoy.db;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.annotation.Size;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Future;

import barlas.noaa.buoy.BuoyConfiguration;
import barlas.noaa.buoy.BuoyExpression;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.BuoyRule;
import barlas.noaa.function.Callback;

/**
 * Buoy DB that performs tasks asynchronously and accepts {@link Callback} for notifying clients.
 */
public interface AsyncBuoyDb {

    /**
     * Get list of {@link BuoyConfiguration} in the desired enabled state.
     */
    @NonNull
    Future<?> getConfigurations(boolean enabled, @NonNull Callback<List<BuoyConfiguration>> callback);

    /**
     * Update {@link BuoyConfiguration}.
     */
    @NonNull
    Future<?> updateConfiguration(@NonNull BuoyConfiguration configuration, @NonNull Callback<Void> callback);

    /**
     * Get list of all {@link BuoyRule}.
     */
    @NonNull
    Future<?> getRules(@NonNull Callback<Map<Long, BuoyRule>> callback);

    /**
     * Get {@link BuoyRule} by ID.
     */
    @NonNull
    Future<?> getRule(long ruleId, @NonNull Callback<BuoyRule> callback);

    /**
     * Create new {@link BuoyRule} with given name.
     */
    @NonNull
    Future<?> createRule(@NonNull String name, @NonNull Callback<Long> callback);

    /**
     * Create new {@link BuoyRule}.
     */
    @NonNull
    Future<?> createRule(@NonNull BuoyRule rule, @NonNull Callback<Long> callback);

    /**
     * Update {@link BuoyRule}.
     */
    @NonNull
    Future<?> updateRule(long ruleId, @NonNull BuoyRule rule, @NonNull Callback<Void> callback);

    /**
     * Update {@link BuoyRule} with new name.
     */
    @NonNull
    Future<?> updateRule(long ruleId, @NonNull String name, @NonNull Callback<Void> callback);

    /**
     * Update {@link BuoyRule} with new sound.
     */
    @NonNull
    Future<?> updateRuleSound(long ruleId, @Nullable String sound, @NonNull Callback<Void> callback);

    /**
     * Update {@link BuoyRule} enabled state.
     */
    @NonNull
    Future<?> updateRule(long ruleId, boolean enabled, @NonNull Callback<Void> callback);

    /**
     * Update {@link BuoyRule} buoy members.
     */
    @NonNull
    Future<?> updateRule(long ruleId, @NonNull Set<String> buoyIds, @NonNull Callback<Void> callback);

    /**
     * Update {@link BuoyRule} expressions.
     */
    @NonNull
    Future<?> updateRule(long ruleId, @NonNull List<BuoyExpression> expressions, @NonNull Callback<Void> callback);

    /**
     * Delete {@link BuoyRule}.
     */
    Future<?> deleteRule(long ruleId, @NonNull Callback<Void> callback);

    /**
     * Get most recent {@link BuoyObservation} for enabled buoys.
     */
    @NonNull
    Future<?> getObservations(boolean enabled, @NonNull Callback<Map<String, BuoyObservation>> callback);

    /**
     * Get {@link List} of most recent {@link BuoyObservation} for buoy.
     */
    @NonNull
    Future<?> getObservations(@NonNull String buoyId, @Size(min = 1) int count, @NonNull Callback<List<BuoyObservation>> callback);

    /**
     * Get {@link List} of all {@link BuoyObservation} since target epoch time for buoy.
     */
    @NonNull
    Future<?> getObservations(@NonNull String buoyId, long time, @NonNull Callback<List<BuoyObservation>> callback);

    /**
     * Get {@link List} of all {@link BuoyObservation} since target epoch time for buoy with limit.
     */
    @NonNull
    Future<?> getObservations(@NonNull String buoyId, long time, @Size(min = 1) int count, @NonNull Callback<List<BuoyObservation>> callback);

}
