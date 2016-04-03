package barlas.noaa.tide;

import android.support.annotation.NonNull;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import barlas.noaa.time.Timed;

/**
 * Data model for tide shift, either high or low.
 */
public class Tide implements Serializable, Timed {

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

    @NonNull
    public static List<Tide> interpolate(@NonNull List<Tide> tides, long interval) {
        List<Tide> list = new ArrayList<>();
        for (int i=0; i<tides.size() - 1; i++) {
            Tide prevTide = tides.get(i);
            Tide nextTide = tides.get(i + 1);
            long prevTime = prevTide.getTime();
            long nextTime = nextTide.getTime();
            double prevLevel = prevTide.getLevel();
            double nextLevel = nextTide.getLevel();
            boolean prevHigh = prevTide.isHigh();
            for (long j=prevTime; j<nextTime; j+=interval) {
                double level = TideInterpolation.level(prevTime, nextTime, j, prevLevel, nextLevel);
                list.add(new Tide(j, level, prevHigh));
            }
        }
        return list;
    }

    /**
     * Find index of closest tide match.
     * Returns -1 if time does not fall into tide range.
     * List is sorted in ascending order.
     */
    public static int find(@NonNull List<Tide> tides, long time) {
        for (int i=0; i<tides.size() - 1; i++) {
            Tide previous = tides.get(i);
            Tide next = tides.get(i + 1);
            if (time >= previous.getTime() && time <= next.getTime()) {
                long prevDiff = time - previous.getTime();
                long nextDiff = next.getTime() - time;
                return prevDiff < nextDiff ? i : i + 1;
            }
        }

        return -1;
    }

    @Override
    public String toString() {
        return String.format("Tide[time=%1$tY-%1$tm-%1$tdT%1$tH:%1$tM, level=%2$.2f, high=%3$s]", new Date(time), level, high);
    }

}
