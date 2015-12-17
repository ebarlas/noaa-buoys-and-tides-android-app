package barlas.noaa.buoy.db;

import android.support.annotation.MainThread;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.annotation.Size;
import android.support.annotation.WorkerThread;

import java.util.List;

import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyCallback;
import barlas.noaa.buoy.BuoyObservation;

/**
 * Persistence interface for {@link BuoyObservation} data.
 */
public interface BuoyDb {

    /**
     * Replace existing {@link BuoyObservation} records with argument.
     * This method may be time-consuming, it should be called from a {@link WorkerThread}.
     */
    @WorkerThread
    void set(@NonNull Buoy buoy, @NonNull List<BuoyObservation> observations);

    /**
     * Get most recent {@link BuoyObservation} for {@link Buoy}
     * This method may be time-consuming, it should be called from a {@link WorkerThread}.
     */
    @Nullable
    @WorkerThread
    BuoyObservation getMostRecent(@NonNull Buoy buoy);

    /**
     * Get {@link List} of most recent {@link BuoyObservation} for {@link Buoy}
     * This method may be time-consuming, it should be called from a {@link WorkerThread}.
     */
    @NonNull
    @WorkerThread
    List<BuoyObservation> getMostRecent(@NonNull Buoy buoy, @Size(min = 1) int count);

    /**
     * Get {@link List} of all {@link BuoyObservation} since target epoch time.
     * This method may be time-consuming, it should be called from a {@link WorkerThread}.
     */
    @NonNull
    @WorkerThread
    List<BuoyObservation> getSince(@NonNull Buoy buoy, long time);

    /**
     * Get {@link List} of most recent {@link BuoyObservation} for {@link Buoy}
     * This method executes asynchronously, it may be called from {@link MainThread}.
     */
    @MainThread
    void getSince(@NonNull Buoy buoy, long time, @NonNull BuoyCallback callback);

    /**
     * Get {@link List} of all {@link BuoyObservation} since target epoch time
     * This method executes asynchronously, it may be called from {@link MainThread}.
     */
    @MainThread
    void getMostRecent(@NonNull Buoy buoy, @Size(min = 1) int count, @NonNull BuoyCallback callback);

}
