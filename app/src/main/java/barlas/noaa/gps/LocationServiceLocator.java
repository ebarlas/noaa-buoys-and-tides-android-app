package barlas.noaa.gps;

import android.support.annotation.NonNull;

public interface LocationServiceLocator {

    @NonNull
    LocationService locationService();

}
