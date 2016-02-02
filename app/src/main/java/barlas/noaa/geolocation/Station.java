package barlas.noaa.geolocation;

import android.support.annotation.NonNull;

import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * NOAA measurement or reference station.
 */
public class Station extends GeoLocation {

    /**
     * Unique identifier for station.
     */
    @NonNull
    private final String id;

    /**
     * Readable station name.
     */
    @NonNull
    private final String name;

    @NonNull
    private final String description;

    public Station(double latitude, double longitude, @NonNull String id, @NonNull String name, @NonNull String description) {
        super(latitude, longitude);
        this.id = id;
        this.name = name;
        this.description = description;
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public String getName() {
        return name;
    }

    @NonNull
    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return name;
    }

    @Override
    public boolean equals(Object obj) {
        return obj != null && obj.getClass().equals(getClass()) && ((Station)obj).id.equals(id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    public static <T> void subtract(List<T> all, List<T> list) {
        Iterator<T> it = all.iterator();
        while (it.hasNext()) {
            if (list.contains(it.next())) {
                it.remove();
            }
        }
    }

    public static Set<String> getStationIds(Iterable<? extends Station> stations) {
        Set<String> ids = new HashSet<>();
        for (Station station : stations) {
            ids.add(station.getId());
        }
        return ids;
    }

    public static String[] getStationNames(List<? extends Station> stations) {
        String[] array = new String[stations.size()];
        for (int i=0; i<array.length; i++) {
            array[i] = stations.get(i).getName();
        }
        return array;
    }

}
