package barlas.noaa.buoy;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import barlas.noaa.geolocation.GeoLocation;

public class Buoys {

    private static final Buoy[] buoys = {
            new Buoy(38.242, -123.301, "46013", "Bodega Bay", "3-meter discus buoy 15 miles west of Bodega Bay and northwest of Point Reyes"),
            new Buoy(37.946, -123.469, "46214", "Point Reyes", "Waverider buoy near Cordell Bank 25 miles west of Point Reyes"),
            new Buoy(37.755, -122.839, "46026", "San Francisco", "3-meter discus buoy in the Gulf of the Farallones, 18 miles west of San Francisco"),
            new Buoy(37.363, -122.881, "46012", "Half Moon Bay", "3-meter discus buoy 25 miles west of Half Moon Bay and 35 miles southwest of San Francisco")
    };

    private static final Map<String, Buoy> indexed = new HashMap<>();

    static {
        for (Buoy buoy : buoys) {
            indexed.put(buoy.getId(), buoy);
        }
    }

    @Nullable
    public static Buoy getBuoy(@NonNull String buoyId) {
        return indexed.get(buoyId);
    }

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
