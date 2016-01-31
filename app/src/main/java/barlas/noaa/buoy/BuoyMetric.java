package barlas.noaa.buoy;

import java.util.Iterator;
import java.util.List;

public enum BuoyMetric {
    WAVE_HEIGHT("Wave Height", "Wave height", "feet"),
    WAVE_DIRECTION("Wave Direction", "Wave direction", "degrees"),
    DOMINANT_PERIOD("Dominant Period", "Dominant period", "seconds"),
    AVERAGE_PERIOD("Average Period", "Average period", "seconds"),
    WIND_SPEED("Wind Speed", "Wind speed", "knots"),
    GUST_SPEED("Gust Speed", "Gust speed", "knots"),
    WIND_DIRECTION("Wind Direction", "Wind direction", "degrees"),
    AIR_TEMPERATURE("Air Temperature", "Air temperature", "degrees"),
    WATER_TEMPERATURE("Water Temperature", "Water temperature", "degrees");

    final String title;
    final String label;
    final String unit;

    BuoyMetric(String title, String label, String unit) {
        this.title = title;
        this.label = label;
        this.unit = unit;
    }

    public String title() {
        return title;
    }

    public String label() {
        return label;
    }

    public String unit() {
        return unit;
    }

    public Double eval(BuoyObservation obs) {
        Number number = doEval(obs);
        return number == null ? null : number.doubleValue();
    }

    private Number doEval(BuoyObservation obs) {
        switch (this) {
            case WAVE_HEIGHT: return obs.getWaveHeight();
            case WAVE_DIRECTION: return obs.getWaveDirection();
            case DOMINANT_PERIOD: return obs.getDominantPeriod();
            case AVERAGE_PERIOD: return obs.getAveragePeriod();
            case WIND_DIRECTION: return obs.getWindDirection();
            case WIND_SPEED: return obs.getWindSpeed();
            case GUST_SPEED: return obs.getWindGustSpeed();
            case AIR_TEMPERATURE: return obs.getAirTemperature();
            case WATER_TEMPERATURE: return obs.getWaterTemperature();
            default: return null;
        }
    }

    public int countConsecutive(List<BuoyObservation> observations) {
        int run = 0;

        Iterator<BuoyObservation> it = observations.iterator();
        double previous = eval(it.next());

        while (it.hasNext()) {
            Double next = eval(it.next());
            if (next == null || next == previous) {
                continue;
            } else if (next < previous && run >= 0) {
                run++;
            } else if (next > previous && run <= 0) {
                run--;
            } else {
                break;
            }

            previous = next;
        }

        return run;
    }

    public Integer findPosition(List<BuoyObservation> observations) {
        for (int i=0; i<observations.size(); i++) {
            if (eval(observations.get(i)) != null) {
                return i;
            }
        }

        return null;
    }

    public BuoyObservation findObservation(List<BuoyObservation> observations) {
        Integer pos = findPosition(observations);
        return pos == null ? null : observations.get(pos);
    }

}
