package barlas.noaa.geolocation;

import barlas.noaa.units.ConversionUtil;

/**
 * Location with a pair of coordinates.
 */
public class GeoLocation {

    private final double latitude;
    private final double longitude;

    public GeoLocation(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public double distanceTo(GeoLocation arg) {
        return ConversionUtil.distance(latitude, longitude, arg.latitude, arg.longitude);
    }

}
