package barlas.noaa.buoy.client;

import android.support.annotation.NonNull;
import android.support.annotation.WorkerThread;

import java.io.IOException;
import java.util.List;

import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyObservation;

/**
 * Query interface for obtaining a {@link BuoyObservation} given a {@link Buoy}.
 */
public interface BuoyClient {

    /**
     * Query observations for a buoy over the last five days.
     */
    @WorkerThread
    @NonNull List<BuoyObservation> getFiveDay(@NonNull Buoy buoy) throws IOException;

    /**
     * Query observations for a buoy over the last forty-five days.
     */
    @WorkerThread
    @NonNull List<BuoyObservation> getFortyFiveDay(@NonNull Buoy buoy) throws IOException;

}
