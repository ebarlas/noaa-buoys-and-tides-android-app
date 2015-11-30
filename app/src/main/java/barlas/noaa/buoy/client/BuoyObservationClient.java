package barlas.noaa.buoy.client;

import android.support.annotation.NonNull;

import java.io.IOException;
import java.util.List;

import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyObservation;

/**
 * Query interface for obtaining a {@link BuoyObservation} given a {@link Buoy}.
 */
public interface BuoyObservationClient {

    /**
     * Query observations for a buoy over the last five days.
     */
    @NonNull List<BuoyObservation> getFiveDay(@NonNull Buoy buoy) throws IOException;

    /**
     * Query observations for a buoy over the last forty-five days.
     */
    @NonNull List<BuoyObservation> getFortyFiveDay(@NonNull Buoy buoy) throws IOException;

}
