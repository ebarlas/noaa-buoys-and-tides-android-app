package barlas.noaa.buoy;

import java.util.Iterator;
import java.util.List;

public enum BuoyMetric {
    WAVE_HEIGHT,
    WAVE_DIRECTION,
    DOMINANT_PERIOD,
    AVERAGE_PERIOD,
    WIND_SPEED,
    GUST_SPEED,
    WIND_DIRECTION,
    AIR_TEMPERATURE,
    WATER_TEMPERATURE;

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
