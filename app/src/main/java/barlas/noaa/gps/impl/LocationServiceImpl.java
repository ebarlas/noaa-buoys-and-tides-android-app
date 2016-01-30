package barlas.noaa.gps.impl;

import android.content.Context;
import android.location.Location;
import android.location.LocationManager;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import barlas.noaa.geolocation.GeoLocation;
import barlas.noaa.gps.LocationService;

/**
 * http://stackoverflow.com/questions/1513485/how-do-i-get-the-current-gps-location-programmatically-in-android
 */
public class LocationServiceImpl implements LocationService {

    @NonNull
    private final Context context;

    public LocationServiceImpl(@NonNull Context context) {
        this.context = context;
    }

    @Nullable
    @Override
    public Location getLastBestLocation() {
        LocationManager locationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);

        Location locationGPS = null;
        Location locationNet = null;
        try {
            locationGPS = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            locationNet = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
        } catch (SecurityException e) {
            return null;
        }

        long GPSLocationTime = 0;
        if (null != locationGPS) {
            GPSLocationTime = locationGPS.getTime();
        }

        long NetLocationTime = 0;

        if (null != locationNet) {
            NetLocationTime = locationNet.getTime();
        }

        if (0 < GPSLocationTime - NetLocationTime) {
            return locationGPS;
        } else {
            return locationNet;
        }
    }

    @Nullable
    @Override
    public GeoLocation getLastBestGeoLocation() {
        Location location = getLastBestLocation();
        return location == null ? null : new GeoLocation(location.getLatitude(), location.getLongitude());
    }
}
