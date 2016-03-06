package barlas.noaa.tide;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * Data model for tide shift, either high or low.
 */
public class Tide implements Serializable {

    /**
     * Unix epoch time.
     */
    private final long time;

    /**
     * Level in feet.
     */
    private final double level;

    /**
     * High or low tide.
     */
    private final boolean high;

    public Tide(long time, double level, boolean high) {
        this.time = time;
        this.level = level;
        this.high = high;
    }

    public long getTime() {
        return time;
    }

    public double getLevel() {
        return level;
    }

    public boolean isHigh() {
        return high;
    }

    public static Tide getPrevious(List<Tide> tides, Tide next) {
        int index = next == null ? 0 : tides.indexOf(next);
        return index == 0 ? null : tides.get(index - 1);
    }

    public static Tide getNext(List<Tide> tides) {
        long now = System.currentTimeMillis();
        for (int i=0; i<tides.size(); i++) {
            Tide tide = tides.get(i);
            if (now < tide.getTime()) {
                return tide;
            }
        }

        return null;
    }

    @Override
    public String toString() {
        return String.format("Tide[time=%1$tY-%1$tm-%1$tdT%1$tH:%1$tM, level=%2$.2f, high=%3$s]", new Date(time), level, high);
    }

}
