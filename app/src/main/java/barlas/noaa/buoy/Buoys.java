package barlas.noaa.buoy;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import barlas.noaa.geolocation.GeoLocation;
import barlas.noaa.geolocation.Station;

public class Buoys {

    private static final Buoy[] buoys = {
            new Buoy(40.888, -124.356, "46244", "Humboldt Bay", "Station 46244 is a Scripps waverider buoy 10 miles west of Eureka and Arcata Bay."),
            new Buoy(40.720, -124.531, "46022", "Eel River", "Station 46022 is an NDBC 3-meter discus buoy 12 miles offshore, 15 miles west of Humboldt Bay, and 20 miles north of Cape Mendocino."),
            new Buoy(40.294, -124.740, "46213", "Cape Mendocino", "Station 46213 is a Scripps waverider buoy 20 miles southwest of Cape Mendocino and 43 miles southwest of Eureka."),
            new Buoy(39.235, -123.974, "46014", "Point Arena", "Station 46014 is an NDBC 2.3-meter foam discus buoy 10 miles southwest of Mendocino and 22 miles northwest of Point Arena."),
            new Buoy(38.242, -123.301, "46013", "Bodega Bay", "Station 46013 is an NDBC 3-meter discus buoy 15 miles west of Bodega Bay and 15 miles northwest of Point Reyes."),
            new Buoy(37.946, -123.469, "46214", "Point Reyes", "Station 46214 is a Scripps waverider buoy near Cordell Bank 25 miles west of Point Reyes."),
            new Buoy(37.755, -122.839, "46026", "San Francisco", "Station 46026 is an NDBC 3-meter discus buoy in the Gulf of the Farallones, 18 miles west of San Francisco."),
            new Buoy(38.050, -129.898, "46059", "West California", "Station 46059 is an NDBC 2.3-meter foam discus 400 miles west of San Francisco."),
            new Buoy(37.363, -122.881, "46012", "Half Moon Bay", "Station 46012 is an NDBC 3-meter discus buoy 25 miles west of Half Moon Bay and 35 miles southwest of San Francisco."),
            new Buoy(36.791, -122.452, "46042", "Monterey", "Station 46042 is an NDBC 3-meter discus buoy west of Monterey Bay, 20 miles southwest of Santa Cruz and 30 miles northwest of Monterey."),
            new Buoy(36.761, -121.947, "46236", "Monterey Canyon Outer", "Station 46236 is a Scripps waverider buoy 8 miles offshore, 13 miles south of Santa Cruz, and 9 miles north of Monterey."),
            new Buoy(36.717, -122.350, "46114", "West Monterey Bay", "Station 46114 is a Scripps waverider buoy 22 miles southwest of Santa Cruz and 22 miles northwest of Monterey."),
            new Buoy(36.342, -122.102, "46239", "Point Sur", "Station 46239 is a Scripps waverider buoy 10 miles offshore, 15 miles northwest of Big Sur, and 15 miles southwest of Carmel."),
            new Buoy(34.956, -121.019, "46011", "Santa Maria", "Station 46011 is an NDBC 3-meter discus buoy 10 miles west of Santa Maria and 25 miles southwest of Pismo Beach."),
            new Buoy(34.458, -120.782, "46218", "Harvest", "Station 46218 is a Scripps waverider buoy 10 miles offshore, 18 miles west of Point Conception, and 31 miles west of Gaviota."),
            new Buoy(34.439, -120.766, "46257", "Harvest Southeast", "Station 46257 is a Scripps waverider buoy 11 miles offshore, 17 miles west of Point Conception, and 30 miles west of Gaviota."),
            new Buoy(34.265, -120.477, "46054", "West Santa Barbara", "Station 46054 is an NDBC 3-meter discus buoy 12 miles south of Point Conception, 15 miles north of San Miguel Island, 20 miles southwest of Gaviota."),
            new Buoy(34.333, -119.803, "46216", "Goleta Point", "Station 46216 is a Scripps waverider buoy 5 miles southeast of Campus Point, 6 miles southwest of Santa Barbara, 18 miles north of Santa Cruz Island."),
            new Buoy(34.167, -119.435, "46217", "Anacapa Passage", "Station 46217 is a Scripps waverider buoy 10 miles southwest of Ventura and 10 miles northeast of Santa Cruz Island."),
            new Buoy(33.674, -120.212, "46069", "South Santa Rosa", "Station 46069 is an NDBC 3-meter discus buoy 16 miles south of Santa Rosa Island and 55 miles southwest of Santa Barbara."),
            new Buoy(33.762, -119.552, "46251", "Santa Cruz Basin", "Station 46251 is a Scripps waverider buoy 17 miles southeast of Santa Cruz Island and 33 miles southwest of Ventura."),
            new Buoy(33.749, -119.053, "46025", "Santa Monica Basin", "Station 46025 is an NDBC 3-meter discus buoy 22 miles southwest of Malibu and 35 miles southwest of Santa Monica."),
            new Buoy(33.855, -118.633, "46221", "Santa Monica Bay", "Station 46221 is a Scripps waverider buoy 13 miles southwest of Santa Monica and 13 miles west of Manhattan Beach."),
            new Buoy(33.618, -118.317, "46222", "San Pedro", "Station 46222 is a Scripps waverider buoy 6 miles south of San Pedro, 10 miles southwest of Long Beach, and 15 miles north of Santa Catalina Island."),
            new Buoy(33.578, -118.184, "46253", "San Pedro South", "Station 46253 is a Scripps waverider buoy 10 miles south of Long Beach, 11 miles southwest of Huntington Beach, and 16 miles northeast of Santa Catalina Island."),
            new Buoy(33.700, -118.201, "46256", "Long Beach Channel", "Station 46256 is a Scripps waverider buoy 3 miles south of Long Beach and 6 miles west of Seal Beach."),
            new Buoy(33.459, -117.767, "46223", "Dana Point", "Station 46223 is a Scripps waverider buoy 3 miles west of Dana Point and 32 miles east of Santa Catalina Island."),
            new Buoy(33.179, -117.471, "46224", "Oceanside Offshore", "Station 46224 is a Scripps waverider buoy 5 miles west of Oceanside and 7 miles northwest of Carlsbad."),
            new Buoy(33.220, -117.439, "46242", "Camp Pendleton Nearshore", "Station 46242 is a Scripps waverider buoy 1.5 miles offshore and 3 miles northwest of Oceanside."),
            new Buoy(32.930, -117.392, "46225", "Torrey Pines Outer", "Station 46225 is a Scripps waverider buoy 7 miles west of Del Mar and 8 miles northwest of Torrey Pines."),
            new Buoy(32.750, -117.500, "46258", "Mission Bay West", "Station 46258 is a Scripps waverider buoy 14 miles west of San Diego."),
            new Buoy(32.530, -117.431, "46232", "Point Loma South", "Station 46232 is a Scripps waverider buoy 14 miles southwest of San Diego and 18 miles west of Tijuana."),
            new Buoy(32.491, -118.035, "46086", "San Clemente Basin", "Station 46086 is an NDBC 3-meter discus buoy 48 miles southwest of San Diego, 53 miles west of Tijuana, and 30 miles southeast of San Clemente Island."),
            new Buoy(32.403, -119.536, "46047", "Tanner Bank", "Station 46047 is an NDBC 3-meter discus buoy 134 miles west of San Diego, 68 miles west of San Clemente Island, and 57 miles south of San Nicolas Island."),
            new Buoy(33.221, -119.881, "46219", "San Nicolas Island", "Station 46219 is a Scripps waverider buoy 18 miles west of San Nicolas Island, 49 miles southeast of Santa Rosa Island, and 75 miles southwest of Ventura."),
            new Buoy(33.400, -119.651, "46255", "Begg Rock", "Station 46255 is a Scripps waverider buoy 10 miles northwest of San Nicolas Island, 39 miles south of Santa Cruz Island, and 57 miles southwest of Ventura."),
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

    @NonNull
    public static List<Buoy> getBuoys(@NonNull List<BuoyConfiguration> configurations) {
        List<Buoy> filtered = new ArrayList<>();
        for (BuoyConfiguration configuration : configurations) {
            filtered.add(Buoys.getBuoy(configuration.getId()));
        }
        return filtered;
    }

}
