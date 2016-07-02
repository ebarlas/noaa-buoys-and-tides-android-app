package barlas.noaa.buoy.db;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.annotation.Size;
import android.support.annotation.WorkerThread;

import java.util.List;
import java.util.Map;
import java.util.Set;

import barlas.noaa.buoy.BuoyConfiguration;
import barlas.noaa.buoy.BuoyExpression;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.BuoyRule;

/**
 * Persistence interface for managing buoy records.
 * Methods may be time-consuming, they should be called from a {@link WorkerThread}.
 */
@WorkerThread
public interface BuoyDb {

    /**
     * Get list of all {@link BuoyConfiguration}.
     */
    @NonNull
    List<BuoyConfiguration> getConfigurations();

    /**
     * Get list of {@link BuoyConfiguration} in the desired enabled state.
     */
    @NonNull
    List<BuoyConfiguration> getConfigurations(boolean enabled);

    /**
     * Get {@link BuoyConfiguration} by buoy ID.
     */
    @NonNull
    BuoyConfiguration getConfiguration(@NonNull String buoyId);

    /**
     * Update {@link BuoyConfiguration}.
     */
    void updateConfiguration(@NonNull BuoyConfiguration configuration);

    /**
     * Get list of all {@link BuoyRule}.
     */
    @NonNull
    Map<Long, BuoyRule> getRules();

    /**
     * Get list of all {@link BuoyRule}.
     */
    @NonNull
    Map<Long, BuoyRule> getRules(boolean enabled);

    /**
     * Get {@link BuoyRule} by ID.
     */
    @NonNull
    BuoyRule getRule(long ruleId);

    /**
     * Create new {@link BuoyRule} with given name.
     */
    long createRule(@NonNull String name);

    /**
     * Create new {@link BuoyRule}.
     */
    long createRule(@NonNull BuoyRule rule);

    /**
     * Update {@link BuoyRule}.
     */
    void updateRule(long ruleId, @NonNull BuoyRule rule);

    /**
     * Update {@link BuoyRule} with new name.
     */
    void updateRule(long ruleId, @NonNull String name);

    /**
     * Update {@link BuoyRule} with new sound.
     */
    void updateRuleSound(long ruleId, @Nullable String sound);

    /**
     * Update {@link BuoyRule} enabled state.
     */
    void updateRule(long ruleId, boolean enabled);

    /**
     * Update {@link BuoyRule} buoy members.
     */
    void updateRule(long ruleId, @NonNull Set<String> buoyIds);

    /**
     * Update {@link BuoyRule} expressions.
     */
    void updateRule(long ruleId, @NonNull List<BuoyExpression> expressions);

    /**
     * Delete {@link BuoyRule}.
     */
    void deleteRule(long ruleId);

    /**
     * Delete all {@link BuoyRule}.
     */
    void deleteRules();

    /**
     * Replace existing {@link BuoyObservation} records with argument.
     */
    void setObservations(@NonNull String buoyId, @NonNull List<BuoyObservation> observations);

    /**
     * Get most recent {@link BuoyObservation} for buoy.
     */
    @Nullable
    BuoyObservation getObservation(@NonNull String buoyId);

    /**
     * Get most recent {@link BuoyObservation} for enabled buoys.
     */
    @NonNull
    Map<String, BuoyObservation> getObservations(boolean enabled);

    /**
     * Get {@link List} of most recent {@link BuoyObservation} for buoy.
     */
    @NonNull
    List<BuoyObservation> getObservations(@NonNull String buoyId, @Size(min = 1) int count);

    /**
     * Get {@link List} of all {@link BuoyObservation} since target epoch time for buoy.
     */
    @NonNull
    List<BuoyObservation> getObservations(@NonNull String buoyId, long time);

    /**
     * Get {@link List} of all {@link BuoyObservation} since target epoch time for buoy.
     */
    @NonNull
    List<BuoyObservation> getObservations(@NonNull String buoyId, long time, int count);

}
