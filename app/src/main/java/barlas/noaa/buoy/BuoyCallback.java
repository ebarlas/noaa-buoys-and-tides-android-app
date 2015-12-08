package barlas.noaa.buoy;

import android.support.annotation.NonNull;

import java.util.List;

/**
 * Callback for {@link BuoyObservation}.
 */
public interface BuoyCallback {

    /**
     * Accept callback with {@link Buoy} and {@link BuoyObservation} list.
     */
    void accept(@NonNull Buoy buoy, @NonNull List<BuoyObservation> observations);

}
