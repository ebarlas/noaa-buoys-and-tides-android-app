package barlas.noaa.buoy.notification;

import android.support.annotation.NonNull;

import java.util.List;

import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.BuoyRule;

public class BuoyNotificationUnit {

    @NonNull
    private final Buoy buoy;
    @NonNull
    private final BuoyObservation observation;
    @NonNull
    private final List<BuoyRule> rules;

    public BuoyNotificationUnit(@NonNull Buoy buoy, @NonNull BuoyObservation observation, @NonNull List<BuoyRule> rules) {
        this.buoy = buoy;
        this.observation = observation;
        this.rules = rules;
    }

    @NonNull
    public Buoy getBuoy() {
        return buoy;
    }

    @NonNull
    public BuoyObservation getObservation() {
        return observation;
    }

    @NonNull
    public List<BuoyRule> getRules() {
        return rules;
    }
}
