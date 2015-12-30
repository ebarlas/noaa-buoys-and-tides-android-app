package barlas.noaa.tide.db;

import android.support.annotation.NonNull;

public class TideConfiguration {

    @NonNull
    private final String id;
    private final boolean enabled;
    private final boolean alertHigh;
    private final boolean alertLow;

    public TideConfiguration(@NonNull String id, boolean enabled, boolean alertHigh, boolean alertLow) {
        this.id = id;
        this.enabled = enabled;
        this.alertHigh = alertHigh;
        this.alertLow = alertLow;
    }

    @NonNull
    public String getId() {
        return id;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isAlertHigh() {
        return alertHigh;
    }

    public boolean isAlertLow() {
        return alertLow;
    }
}
