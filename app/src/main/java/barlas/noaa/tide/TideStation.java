package barlas.noaa.tide;

import android.support.annotation.NonNull;

import barlas.noaa.geolocation.Station;

/**
 * Tide station details, including geo-location, station ID, and optional reference-offset figures.
 */
public class TideStation extends Station {

    /**
     * Reference ID, for tide stations that are measured as offsets from a reference.
     * For tide stations that do not require a reference, this is equal to {@link #id}.
     */
    private final String referenceId;

    /**
     * Low tide time offset from reference in minutes.
     */
    private final int lowTideTimeOffsetMinutes;

    /**
     * High tide time offset from reference in minutes.
     */
    private final int highTideTimeOffsetMinutes;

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

    public TideStation(double latitude, double longitude, @NonNull String id, @NonNull String name, @NonNull String referenceId, int lowTideTimeOffsetMinutes, int highTideTimeOffsetMinutes, double lowTideHeightOffset, double highTideHeightOffset, boolean multiplicativeHeightOffset) {
        super(latitude, longitude, id, name);
        this.referenceId = referenceId;
        this.lowTideTimeOffsetMinutes = lowTideTimeOffsetMinutes;
        this.highTideTimeOffsetMinutes = highTideTimeOffsetMinutes;
        this.lowTideHeightOffset = lowTideHeightOffset;
        this.highTideHeightOffset = highTideHeightOffset;
        this.multiplicativeHeightOffset = multiplicativeHeightOffset;
    }

    @NonNull
    public String getReferenceId() {
        return referenceId;
    }

    public int getLowTideTimeOffsetMinutes() {
        return lowTideTimeOffsetMinutes;
    }

    public int getHighTideTimeOffsetMinutes() {
        return highTideTimeOffsetMinutes;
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

}
