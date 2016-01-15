package barlas.noaa.geolocation;

import android.support.annotation.NonNull;

import java.util.Comparator;

public class ProximityComparator<T extends GeoLocation> implements Comparator<T> {

    @NonNull
    private final GeoLocation location;

    public ProximityComparator(@NonNull GeoLocation location) {
        this.location = location;
    }

    @Override
    public int compare(T left, T right) {
        return Double.valueOf(location.distanceTo(left)).compareTo(location.distanceTo(right));
    }

}
