package barlas.noaa.buoy;

import android.support.annotation.NonNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import barlas.noaa.geolocation.GeoLocation;

public class Buoys {

    private static final Buoy[] buoys = {
            new Buoy(38.242, -123.301, "46013", "Bodega Bay"),
            new Buoy(37.946, -123.469, "46214", "Point Reyes")
    };

    @NonNull
    public static List<Buoy> getBuoys() {
        return new ArrayList<>(Arrays.asList(buoys));
    }

    @NonNull
    public static List<Buoy> getBuoysOrderByDistance(@NonNull GeoLocation location) {
        List<Buoy> buoys = getBuoys();
        location.orderByDistance(buoys);
        return buoys;
    }

    @NonNull
    public static List<Buoy> getBuoysInRange(@NonNull GeoLocation location, double distance) {
        List<Buoy> buoys = getBuoys();
        location.filterByProximity(buoys, distance);
        return buoys;
    }

}
