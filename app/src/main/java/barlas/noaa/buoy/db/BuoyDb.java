package barlas.noaa.buoy.db;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import java.util.List;

import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyObservation;

/**
 * Persistence interface for {@link BuoyObservation} data.
 */
public interface BuoyDb {

    /**
     * Replace existing {@link BuoyObservation} records with argument.
     */
    void set(@NonNull Buoy buoy, @NonNull List<BuoyObservation> observations);

    /**
     * Get most recent {@link BuoyObservation} for {@link Buoy}
     */
    @Nullable BuoyObservation getMostRecent(@NonNull Buoy buoy);

    /**
     * Get {@link List} of most recent {@link BuoyObservation} for {@link Buoy}
     */
    @NonNull List<BuoyObservation> getMostRecent(@NonNull Buoy buoy, int count);

    /**
     * Get {@link List} of all {@link BuoyObservation} since target epoch time
     */
    @NonNull List<BuoyObservation> getSince(@NonNull Buoy buoy, long time);

}
