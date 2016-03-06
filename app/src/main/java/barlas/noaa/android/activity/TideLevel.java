package barlas.noaa.android.activity;

import java.util.ArrayList;
import java.util.List;

import barlas.noaa.tide.Tide;
import barlas.noaa.tide.TideInterpolation;

public class TideLevel {

    private final long time;
    private final double level;
    private final Boolean high;

    public TideLevel(long time, double level, Boolean high) {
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

    public Boolean getHigh() {
        return high;
    }

    public static List<TideLevel> convert(List<Tide> tides, long interval) {
        List<TideLevel> list = new ArrayList<>();
        for (int i=0; i<tides.size() - 1; i++) {
            Tide prevTide = tides.get(i);
            Tide nextTide = tides.get(i + 1);
            long prevTime = prevTide.getTime();
            long nextTime = nextTide.getTime();
            double prevLevel = prevTide.getLevel();
            double nextLevel = nextTide.getLevel();
            for (long j=prevTime; j<nextTime; j+=interval) {
                double level = TideInterpolation.level(prevTime, nextTime, j, prevLevel, nextLevel);
                list.add(new TideLevel(j, level, j==prevTime ? prevTide.isHigh() : null));
            }
        }
        return list;
    }

    public static int find(List<TideLevel> tideLevels, long time) {
        for (int i=0; i<tideLevels.size() - 1; i++) {
            TideLevel previous = tideLevels.get(i);
            TideLevel next = tideLevels.get(i + 1);
            if (time >= previous.getTime() && time <= next.getTime()) {
                long prevDiff = time - previous.getTime();
                long nextDiff = next.getTime() - time;
                return prevDiff < nextDiff ? i : i + 1;
            }
        }

        return -1;
    }

}
