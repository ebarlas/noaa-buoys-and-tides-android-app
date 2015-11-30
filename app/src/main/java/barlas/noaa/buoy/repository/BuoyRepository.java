package barlas.noaa.buoy.repository;

import android.support.annotation.NonNull;

import java.util.List;

import barlas.noaa.buoy.Buoy;

/**
 * Repository for all buoys.
 */
public interface BuoyRepository {

    /**
     * Get mutable {@link List} of all buoys
     */
    @NonNull List<Buoy> getBuoys();

    /**
     * Get mutable {@link List} of all buoys, order by proximity to global coordinates
     * @param latitude north-positive
     * @param longitude east-positive
     */
    @NonNull List<Buoy> getBuoysOrderByDistance(double latitude, double longitude);

    /**
     * Get mutable {@link List} of buoys within a distance to global coordinates
     * @param latitude north-positive
     * @param longitude east-positive
     */
    @NonNull List<Buoy> getBuoysInRange(double longitude, double latitude, double distance);

}
