package barlas.noaa.buoy.repository.memory;

import android.support.annotation.NonNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.repository.BuoyRepository;
import barlas.noaa.units.ConversionUtil;

public class InMemoryBuoyRepository implements BuoyRepository {

    private final Buoy[] buoys;

    public InMemoryBuoyRepository(Buoy[] buoys) {
        this.buoys = buoys;
    }

    @Override
    public @NonNull List<Buoy> getBuoys() {
        return new ArrayList<>(Arrays.asList(buoys));
    }

    @Override
    public @NonNull List<Buoy> getBuoysOrderByDistance(double latitude, double longitude) {
        List<Buoy> buoys = getBuoys();
        DistanceComparator comparator = new DistanceComparator(latitude, longitude);
        Collections.sort(buoys, comparator);
        return buoys;
    }

    @Override
    public @NonNull List<Buoy> getBuoysInRange(double latitude, double longitude, double distance) {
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
