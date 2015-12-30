package barlas.noaa.tide.client;

import android.support.annotation.NonNull;
import android.support.annotation.WorkerThread;

import java.io.IOException;
import java.util.List;

import barlas.noaa.tide.Tide;

/**
 * Query interface for obtaining a list of {@link Tide} given a tide station ID.
 * Methods may be time-consuming, they should be called from a {@link WorkerThread}.
 */
@WorkerThread
public interface TideClient {

    /**
     * Query tides over a period for a specific station.
     */
    @NonNull
    List<Tide> query(@NonNull String stationId, long from, long to) throws IOException;

}
