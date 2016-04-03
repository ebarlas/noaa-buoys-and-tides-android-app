package barlas.noaa.buoy;

import android.support.annotation.Nullable;

import barlas.noaa.time.Timed;

/**
 * Observation data for a buoy.  Individual observation data points may be null.
 * NOAA online resource: http://www.ndbc.noaa.gov/measdes.shtml#stdmet
 */
public class BuoyObservation implements Timed {

    private long time; // epoch milliseconds
    private @Nullable Integer windDirection; // degrees 0-360
    private @Nullable Double windSpeed; // knots
    private @Nullable Double windGustSpeed; // knots
    private @Nullable Double waveHeight; // feet
    private @Nullable Integer waveDirection; // degrees 0-360
    private @Nullable Double dominantPeriod; // seconds
    private @Nullable Double averagePeriod; // seconds
    private @Nullable Double airTemperature; // degrees fahrenheit
    private @Nullable Double waterTemperature; // degrees fahrenheit

    public long getTime() {
        return time;
    }

    public void setTime(long time) {
        this.time = time;
    }

    public @Nullable Integer getWindDirection() {
        return windDirection;
    }

    public void setWindDirection(@Nullable Integer windDirection) {
        this.windDirection = windDirection;
    }

    public @Nullable Double getWindSpeed() {
        return windSpeed;
    }

    public void setWindSpeed(@Nullable Double windSpeed) {
        this.windSpeed = windSpeed;
    }

    public @Nullable Double getWindGustSpeed() {
        return windGustSpeed;
    }

    public void setWindGustSpeed(@Nullable Double windGustSpeed) {
        this.windGustSpeed = windGustSpeed;
    }

    public @Nullable Double getWaveHeight() {
        return waveHeight;
    }

    public void setWaveHeight(@Nullable Double waveHeight) {
        this.waveHeight = waveHeight;
    }

    public @Nullable Integer getWaveDirection() {
        return waveDirection;
    }

    public void setWaveDirection(@Nullable Integer waveDirection) {
        this.waveDirection = waveDirection;
    }

    public @Nullable Double getDominantPeriod() {
        return dominantPeriod;
    }

    public void setDominantPeriod(@Nullable Double dominantPeriod) {
        this.dominantPeriod = dominantPeriod;
    }

    public @Nullable Double getAveragePeriod() {
        return averagePeriod;
    }

    public void setAveragePeriod(@Nullable Double averagePeriod) {
        this.averagePeriod = averagePeriod;
    }

    public @Nullable Double getAirTemperature() {
        return airTemperature;
    }

    public void setAirTemperature(@Nullable Double airTemperature) {
        this.airTemperature = airTemperature;
    }

    public @Nullable Double getWaterTemperature() {
        return waterTemperature;
    }

    public void setWaterTemperature(@Nullable Double waterTemperature) {
        this.waterTemperature = waterTemperature;
    }
}
