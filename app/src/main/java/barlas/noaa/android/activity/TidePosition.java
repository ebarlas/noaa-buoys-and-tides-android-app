package barlas.noaa.android.activity;

import java.util.List;

import barlas.noaa.tide.Tide;
import barlas.noaa.tide.TideInterpolation;

public class TidePosition {

    private final long time;
    private final double level;
    private final Tide previous;
    private final Tide next;

    public TidePosition(long time, double level, Tide previous, Tide next) {
        this.time = time;
        this.level = level;
        this.previous = previous;
        this.next = next;
    }

    public long getTime() {
        return time;
    }

    public double getLevel() {
        return level;
    }

    public Tide getPrevious() {
        return previous;
    }

    public Tide getNext() {
        return next;
    }

    public static TidePosition now(List<Tide> tides) {
        Tide next = Tide.getNext(tides);
        if (next == null) return null;

        Tide prev = Tide.getPrevious(tides, next);
        if (prev == null) return null;

        long now = System.currentTimeMillis();
        double range = next.getLevel() - prev.getLevel();
        double levelPercent = TideInterpolation.level(prev.getTime(), next.getTime(), now);
        double level = prev.getLevel() + range * levelPercent;

        return new TidePosition(now, level, prev, next);
    }

}
