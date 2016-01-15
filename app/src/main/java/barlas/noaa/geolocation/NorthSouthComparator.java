package barlas.noaa.geolocation;

import java.util.Comparator;

public class NorthSouthComparator<T extends Station> implements Comparator<T> {

    @Override
    public int compare(T left, T right) {
        return Double.valueOf(right.getLatitude()).compareTo(left.getLatitude());
    }

}
