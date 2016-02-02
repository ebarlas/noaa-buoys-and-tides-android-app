package barlas.noaa.buoy.client;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.annotation.WorkerThread;

import java.io.IOException;
import java.util.List;

import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.http.Modified;

/**
 * Query interface for obtaining a {@link BuoyObservation} given a buoy ID.
 * Methods may be time-consuming, they should be called from a {@link WorkerThread}.
 */
@WorkerThread
public interface BuoyClient {

    /**
     * Query observations for a buoy over the last five days.
     */
    @NonNull
    List<BuoyObservation> getFiveDay(@NonNull String buoyId) throws IOException;

    /**
     * Query observations for a buoy over the last forty-five days.
     */
    @NonNull
    List<BuoyObservation> getFortyFiveDay(@NonNull String buoyId) throws IOException;

    /**
     * Query observations for a buoy over the last forty-five days.
     */
    @Nullable
    Modified<List<BuoyObservation>> getFortyFiveDayIfModified(@NonNull String buoyId, @Nullable String lastModified) throws IOException;

}
