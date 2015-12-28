package barlas.noaa.buoy;

import android.support.annotation.NonNull;

public class BuoyConfiguration {

    @NonNull
    private final String id;
    private final boolean enabled;

    public BuoyConfiguration(@NonNull String id, boolean enabled) {
        this.id = id;
        this.enabled = enabled;
    }

    @NonNull
    public String getId() {
        return id;
    }

    public boolean isEnabled() {
        return enabled;
    }

}
