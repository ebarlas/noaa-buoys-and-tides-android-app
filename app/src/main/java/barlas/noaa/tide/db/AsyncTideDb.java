package barlas.noaa.tide.db;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import java.util.List;
import java.util.concurrent.Future;

import barlas.noaa.function.Callback;
import barlas.noaa.tide.Tide;

/**
 * Tide DB that performs tasks asynchronously and accepts {@link Callback} for notifying clients.
 */
public interface AsyncTideDb {

    /**
     * Get list of {@link TideConfiguration} in the desired enabled state.
     */
    @NonNull
    Future<?> getConfigurations(boolean enabled, @NonNull Callback<List<TideConfiguration>> callback);

    /**
     * Update {@link TideConfiguration}.
     */
    @NonNull
    Future<?> updateConfiguration(@NonNull TideConfiguration configuration, @NonNull Callback<Void> callback);

    /**
     * Update {@link TideConfiguration}.
     */
    @NonNull
    Future<?> updateConfiguration(@NonNull String stationId, boolean enabled, @NonNull Callback<Void> callback);

    /**
     * Get list tides during time period.  Returned {@link Tide} list in
     * descending order, with later tides occurring first.
     */
    @NonNull
    Future<?> getTides(@NonNull String stationId, long from, long to, @NonNull Callback<List<Tide>> callback);

    /**
     * Get previous and next tides given time.  Returned {@link Tide} list in
     * ascending order, with previous tide occurring first.
     */
    @Nullable
    Future<?> getTides(@NonNull String stationId, long time, @NonNull Callback<List<Tide>> callback);

    /**
     * Get previous {@link Tide} given a station ID and a reference time.
     */
    @Nullable
    Future<?> getPreviousTide(@NonNull String stationId, long time, @NonNull Callback<Tide> callback);

}
