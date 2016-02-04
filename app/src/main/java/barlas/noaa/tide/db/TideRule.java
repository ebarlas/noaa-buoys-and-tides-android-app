package barlas.noaa.tide.db;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import java.io.Serializable;
import java.util.Set;

public class TideRule implements Serializable {

    @NonNull
    private final String name;
    @Nullable
    private final String sound;
    @NonNull
    private final Set<String> stationIds;
    private final boolean enabled;
    private final boolean highTide;
    private final boolean lowTide;

    public TideRule(@NonNull String name, @Nullable String sound, @NonNull Set<String> stationIds, boolean enabled, boolean highTide, boolean lowTide) {
        this.name = name;
        this.sound = sound;
        this.stationIds = stationIds;
        this.enabled = enabled;
        this.highTide = highTide;
        this.lowTide = lowTide;
    }

    @NonNull
    public String getName() {
        return name;
    }

    @Nullable
    public String getSound() {
        return sound;
    }

    @NonNull
    public Set<String> getStationIds() {
        return stationIds;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isHighTide() {
        return highTide;
    }

    public boolean isLowTide() {
        return lowTide;
    }
}
