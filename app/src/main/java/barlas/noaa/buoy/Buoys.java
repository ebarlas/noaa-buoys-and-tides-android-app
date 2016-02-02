package barlas.noaa.buoy;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import barlas.noaa.geolocation.GeoLocation;
import barlas.noaa.geolocation.Station;

public class Buoys {

    private static final Buoy[] buoys = {
            new Buoy(40.888, -124.356, "46244", "Humboldt Bay", "Waverider buoy 10 miles west of Eureka and Arcata Bay"),
            new Buoy(40.720, -124.531, "46022", "Eel River", "3-meter discus buoy 12 miles offshore, 15 miles west of Humboldt Bay, and 20 miles north of Cape Mendocino"),
            new Buoy(40.294, -124.740, "46213", "Cape Mendocino", "Waverider buoy 20 miles southwest of Cape Mendocino and 43 miles southwest of Eureka"),
            new Buoy(39.235, -123.974, "46014", "Point Arena", "2.3-meter foam discus buoy 10 miles southwest of Mendocino and 22 miles northwest of Point Arena"),
            new Buoy(38.242, -123.301, "46013", "Bodega Bay", "3-meter discus buoy 15 miles west of Bodega Bay and 15 miles northwest of Point Reyes"),
            new Buoy(37.946, -123.469, "46214", "Point Reyes", "Waverider buoy near Cordell Bank 25 miles west of Point Reyes"),
            new Buoy(37.755, -122.839, "46026", "San Francisco", "3-meter discus buoy in the Gulf of the Farallones, 18 miles west of San Francisco"),
            new Buoy(37.363, -122.881, "46012", "Half Moon Bay", "3-meter discus buoy 25 miles west of Half Moon Bay and 35 miles southwest of San Francisco"),
            new Buoy(36.791, -122.452, "46042", "Monterey", "3-meter discus buoy due west of Monterey Bay, 20 miles southwest of Santa Cruz and 30 miles northwest of Monterey")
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

    public static List<Buoy> getDifference(List<Buoy> list) {
        List<Buoy> disabled = Buoys.getBuoys();
        Station.subtract(disabled, list);
        return disabled;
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
