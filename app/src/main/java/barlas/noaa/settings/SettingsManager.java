package barlas.noaa.settings;

public interface SettingsManager {

    /**
     * Set after-hours silent option.
     */
    void setSilentAfterHours(boolean silent);

    /**
     * Set after hour and minute silent option.
     */
    void setSilentAfter(int hour, int minute);

    /**
     * Set before hour and minute silent option.
     */
    void setSilentBefore(int hour, int minute);

    /**
     * Check if silent after-hours.
     */
    boolean isSilentAfterHours();

    /**
     * Check if silent after-hours at a specific time.
     */
    boolean isSilentAfterHours(long time);

    /**
     * Get silent after hour.
     */
    int getSilentAfterHour();

    /**
     * Get silent after minute.
     */
    int getSilentAfterMinute();

    /**
     * Get silent before hour.
     */
    int getSilentBeforeHour();

    /**
     * Get silent before minute.
     */
    int getSilentBeforeMinute();

}
