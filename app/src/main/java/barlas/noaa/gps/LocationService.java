package barlas.noaa.gps;

import android.location.Location;
import android.support.annotation.Nullable;

public interface LocationService {

    @Nullable
    Location getLastBestLocation();

}
