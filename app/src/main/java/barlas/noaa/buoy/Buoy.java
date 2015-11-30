package barlas.noaa.buoy;

import android.support.annotation.NonNull;

import java.io.Serializable;

/**
 * Buoy station detail
 */
public class Buoy implements Serializable {

    private final @NonNull String id;
    private final @NonNull String name;
    private final double longitude;
    private final double latitude;

    public Buoy(@NonNull String id, @NonNull String name, double latitude, double longitude) {
        this.id = id;
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public @NonNull String getId() {
        return id;
    }

    public @NonNull String getName() {
        return name;
    }

    public double getLongitude() {
        return longitude;
    }

    public double getLatitude() {
        return latitude;
    }

    @Override
    public String toString() {
        return name;
    }

    @Override
    public boolean equals(Object obj) {
        return obj != null && obj instanceof Buoy && ((Buoy)obj).id.equals(id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
