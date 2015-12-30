package barlas.noaa.tide.db;

import android.support.annotation.NonNull;

import java.util.concurrent.Future;

import barlas.noaa.function.Callback;

/**
 * Tide DB that performs tasks asynchronously and accepts {@link Callback} for notifying clients.
 */
public interface AsyncTideDb {

    /**
     * Update {@link TideConfiguration}.
     */
    @NonNull
    Future<?> updateConfiguration(@NonNull TideConfiguration configuration, @NonNull Callback<Void> callback);

}
