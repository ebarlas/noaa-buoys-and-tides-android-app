package barlas.noaa.geolocation;

import java.util.Comparator;

public class AlphabeticComparator<T extends Station> implements Comparator<T> {

    @Override
    public int compare(T left, T right) {
        return left.getName().compareToIgnoreCase(right.getName());
    }

}
