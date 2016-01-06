package barlas.noaa.tide;

import android.support.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import barlas.noaa.geolocation.Station;

/**
 * Tide station details, including geo-location, station ID, and optional reference-offset figures.
 */
public class TideStation extends Station {

    private static final long MILLIS_PER_MIN = TimeUnit.MINUTES.toMillis(1);

    /**
     * Reference ID, for tide stations that are measured as offsets from a reference.
     * For tide stations that do not require a reference, this is equal to {@link #id}.
     */
    private final String referenceId;

    /**
     * Low tide time offset from reference in minutes.
     */
    private final int lowTideTimeOffset;

    /**
     * High tide time offset from reference in minutes.
     */
    private final int highTideTimeOffset;

    /**
     * Low tide height offset in feet.
     */
    private final double lowTideHeightOffset;

    /**
     * High tide height offset in feet.
     */
    private final double highTideHeightOffset;

    /**
     * Flag indicating if height offset is multiplicative or additive.
     */
    private final boolean multiplicativeHeightOffset;

    public TideStation(double latitude, double longitude, @NonNull String id, @NonNull String name, @NonNull String description, @NonNull String referenceId, int lowTideTimeOffset, int highTideTimeOffset, double lowTideHeightOffset, double highTideHeightOffset, boolean multiplicativeHeightOffset) {
        super(latitude, longitude, id, name, description);
        this.referenceId = referenceId;
        this.lowTideTimeOffset = lowTideTimeOffset;
        this.highTideTimeOffset = highTideTimeOffset;
        this.lowTideHeightOffset = lowTideHeightOffset;
        this.highTideHeightOffset = highTideHeightOffset;
        this.multiplicativeHeightOffset = multiplicativeHeightOffset;
    }

    @NonNull
    public String getReferenceId() {
        return referenceId;
    }

    public int getLowTideTimeOffset() {
        return lowTideTimeOffset;
    }

    public int getHighTideTimeOffset() {
        return highTideTimeOffset;
    }

    public double getLowTideHeightOffset() {
        return lowTideHeightOffset;
    }

    public double getHighTideHeightOffset() {
        return highTideHeightOffset;
    }

    public boolean isMultiplicativeHeightOffset() {
        return multiplicativeHeightOffset;
    }

    @NonNull
    public Tide apply(@NonNull Tide reference) {
        return new Tide(
                reference.getTime() + (reference.isHigh()
                        ? highTideTimeOffset * MILLIS_PER_MIN
                        : lowTideTimeOffset * MILLIS_PER_MIN),
                multiplicativeHeightOffset
                        ? reference.getLevel() * (reference.isHigh() ? highTideHeightOffset : lowTideHeightOffset)
                        : reference.getLevel() + (reference.isHigh() ? highTideHeightOffset : lowTideHeightOffset),
                reference.isHigh());
    }

    @NonNull
    public List<Tide> apply(@NonNull List<Tide> references) {
        List<Tide> applied = new ArrayList<>();
        for (Tide reference : references) {
            applied.add(apply(reference));
        }
        return applied;
    }

}
