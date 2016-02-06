package barlas.noaa.tide;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import barlas.noaa.geolocation.GeoLocation;
import barlas.noaa.geolocation.Station;

public class TideStations {

    private static final TideStation[] stations = {
            new TideStation(38.2283, -122.6130, "9415584", "Petaluma River, Upper Drawbridge", "Petaluma River tidal slough at the Petaluma Marina, 10 miles northwest of San Pablo Bay", "9414290", 179, 131, 0.82, 1.15, true),
            new TideStation(38.2283, -122.9770, "9415469", "Tomales Bay Entrance", "Mouth of Tomales Bay, 1 mile southeast of Tomales Point and 10 miles northwest of Inverness", "9414290", 20, -12, 0.91, 0.87, true),
            new TideStation(38.1900, -122.9170, "9415396", "Blakes Landing, Tomales Bay", "Tomales Bay interior, 5 miles southeast of Tomales Point and 6 miles north of Inverness", "9414290", 75, 32, 0.79, 0.86, true),
            new TideStation(38.1617, -122.8930, "9415339", "Marshall, Tomales Bay", "Tomales Bay interior, 8 miles southeast of Tomales Point and 3 miles north of Inverness", "9414290", 76, 38, -0.10, -0.60, false),
            new TideStation(37.8183, -122.5280, "9414906", "Point Bonita, Bonita Cove", "Point Bonita Lighthouse, 3 miles west of the Golden Gate Bridge", "9414290", -10, -17, 0, 0.30, false),
            new TideStation(37.8067, -122.4650, "9414290", "San Francisco", "The South end of the Golden Gate Bridge, between Fort Point and the Yacht Harbor", "9414290", 0, 0, 0, 0, false),
            new TideStation(37.8267, -122.4170, "9414792", "Alcatraz Island", "Alcatraz Island, 1 mile north of San Francisco, 2 miles west of Treasure Island, and 2 miles south of Angel Island", "9414290", 18, 14, 0, 0, false),
            new TideStation(37.8100, -122.4130, "9414305", "San Francisco, North Point, Pier 41", "Pier 41 in downtown San Francisco", "9414290", 11, 13, 0, 0.20, false)
    };

    private static final Map<String, TideStation> indexed = new HashMap<>();

    static {
        for (TideStation station : stations) {
            indexed.put(station.getId(), station);
        }
    }

    @Nullable
    public static TideStation getTideStation(@NonNull String stationId) {
        return indexed.get(stationId);
    }

    @NonNull
    public static List<TideStation> getTideStations() {
        return new ArrayList<>(Arrays.asList(stations));
    }

    public static List<TideStation> getDifference(List<TideStation> list) {
        List<TideStation> disabled = TideStations.getTideStations();
        Station.subtract(disabled, list);
        return disabled;
    }

    @NonNull
    public static List<TideStation> getTideStationsOrderByDistance(@NonNull GeoLocation location) {
        List<TideStation> stations = getTideStations();
        location.orderByDistance(stations);
        return stations;
    }

    @NonNull
    public static List<TideStation> getTideStationsInRange(@NonNull GeoLocation location, double distance) {
        List<TideStation> stations = getTideStations();
        location.filterByProximity(stations, distance);
        return stations;
    }

}
