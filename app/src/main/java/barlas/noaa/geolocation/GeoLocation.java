package barlas.noaa.geolocation;

import android.support.annotation.NonNull;

import java.io.Serializable;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import barlas.noaa.units.ConversionUtil;

/**
 * Location with a pair of coordinates.
 */
public class GeoLocation implements Serializable {

    private final double latitude;
    private final double longitude;

    public GeoLocation(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public double distanceTo(@NonNull GeoLocation arg) {
        return ConversionUtil.distance(latitude, longitude, arg.latitude, arg.longitude);
    }

    public void orderByDistance(@NonNull List<? extends GeoLocation> list) {
        Collections.sort(list, new ProximityComparator<>(this));
    }

    public void filterByProximity(@NonNull List<? extends GeoLocation> list, double distance) {
        Iterator<? extends GeoLocation> it = list.iterator();
        while(it.hasNext()) {
            GeoLocation location = it.next();
            if (location.distanceTo(this) > distance) {
                it.remove();
            }
        }
    }

}
