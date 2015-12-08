package barlas.noaa.buoy.task;

import android.support.annotation.NonNull;

import barlas.noaa.buoy.BuoyCallback;

/**
 * Observable interface for buoy observations.
 */
public interface BuoyObservable {

    /**
     * Register {@link BuoyCallback} for buoy observations.
     */
    void register(@NonNull BuoyCallback callback);

    /**
     * Unregister {@link BuoyCallback} for buoy observations.
     */
    void unregister(@NonNull BuoyCallback callback);

}
