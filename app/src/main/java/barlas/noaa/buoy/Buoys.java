package barlas.noaa.buoy;

import android.support.annotation.NonNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import barlas.noaa.geolocation.DistanceComparator;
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
    public static List<Buoy> getBuoysOrderByDistance(GeoLocation location) {
        List<Buoy> buoys = getBuoys();
        DistanceComparator<Buoy> comparator = new DistanceComparator<>(location);
        Collections.sort(buoys, comparator);
        return buoys;
    }

    @NonNull
    public static List<Buoy> getBuoysInRange(GeoLocation location, double distance) {
        List<Buoy> buoys = getBuoys();

        Iterator<Buoy> it = buoys.iterator();
        while(it.hasNext()) {
            Buoy buoy = it.next();
            if (location.distanceTo(buoy) > distance) {
                it.remove();
            }
        }

        return buoys;
    }

}
