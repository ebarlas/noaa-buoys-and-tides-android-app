package barlas.noaa.buoy;

import android.support.annotation.NonNull;

import barlas.noaa.geolocation.Station;

/**
 * Buoy station details.
 */
public class Buoy extends Station {

    public Buoy(double latitude, double longitude, @NonNull String id, @NonNull String name) {
        super(latitude, longitude, id, name);
    }

}
