package barlas.noaa.tide;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import barlas.noaa.geolocation.GeoLocation;
import barlas.noaa.geolocation.Station;

public class TideStations {

    private static final TideStation[] stations = {
            new TideStation(38.2283, -122.6130, "9415584", "Upper Drawbridge, Petaluma River", "", "9414290", 179, 131, 0.82, 1.15, true),
            new TideStation(38.2283, -122.9770, "9415469", "Tomales Bay Entrance", "", "9414290", 20, -12, 0.91, 0.87, true)
    };

    @NonNull
    public static List<TideStation> getTideStations() {
        return new ArrayList<>(Arrays.asList(stations));
    }

    @Nullable
    public static TideStation find(String id) {
        return Station.find(stations, id);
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
