package barlas.noaa.geolocation;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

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

    @Nullable
    public static <T extends Station> T find(@NonNull T[] stations, @NonNull String id) {
        for (T station : stations) {
            if (station.getId().equals(id)) {
                return station;
            }
        }

        return null;
    }

}
