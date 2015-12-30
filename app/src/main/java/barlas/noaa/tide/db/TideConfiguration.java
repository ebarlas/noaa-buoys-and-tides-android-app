package barlas.noaa.tide.db;

import android.support.annotation.NonNull;

public class TideConfiguration {

    @NonNull
    private final String id;
    private final boolean enabled;

    public TideConfiguration(@NonNull String id, boolean enabled) {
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
