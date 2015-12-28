package barlas.noaa.buoy;

import android.support.annotation.NonNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

import barlas.noaa.units.ConversionUtil;

public class Buoys {

    private static final Buoy[] buoys = {
            new Buoy("46013", "Bodega Bay", 38.242, -123.301),
            new Buoy("46214", "Point Reyes", 37.946, -123.469)
    };

    @NonNull
    public static List<Buoy> getBuoys() {
        return new ArrayList<>(Arrays.asList(buoys));
    }

    @NonNull
    public static List<Buoy> getBuoysOrderByDistance(double latitude, double longitude) {
        List<Buoy> buoys = getBuoys();
        DistanceComparator comparator = new DistanceComparator(latitude, longitude);
        Collections.sort(buoys, comparator);
        return buoys;
    }

    @NonNull
    public static List<Buoy> getBuoysInRange(double latitude, double longitude, double distance) {
        List<Buoy> buoys = getBuoys();

        Iterator<Buoy> it = buoys.iterator();
        while(it.hasNext()) {
            Buoy buoy = it.next();
            if (ConversionUtil.distance(latitude, longitude, buoy.getLatitude(), buoy.getLongitude()) > distance) {
                it.remove();
            }
        }

        return buoys;
    }

    static class DistanceComparator implements Comparator<Buoy> {
        final double latitude;
        final double longitude;

        DistanceComparator(double latitude, double longitude) {
            this.latitude = latitude;
            this.longitude = longitude;
        }

        @Override
        public int compare(Buoy left, Buoy right) {
            return Double.valueOf(ConversionUtil.distance(latitude, longitude, left.getLatitude(), left.getLongitude()))
                    .compareTo(ConversionUtil.distance(latitude, longitude, right.getLatitude(), right.getLongitude()));
        }
    }

}
