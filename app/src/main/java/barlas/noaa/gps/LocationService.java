package barlas.noaa.gps;

import android.location.Location;
import android.support.annotation.Nullable;

import barlas.noaa.geolocation.GeoLocation;

public interface LocationService {

    @Nullable
    Location getLastBestLocation();

    @Nullable
    GeoLocation getLastBestGeoLocation();

}
