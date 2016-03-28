package barlas.noaa.android.activity;

import android.support.annotation.NonNull;

import java.util.List;

import barlas.noaa.tide.Tide;
import barlas.noaa.tide.TideInterpolation;

public class TideNow {

    @NonNull
    private final Tide previous;
    @NonNull
    private final Tide next;
    @NonNull
    private final Tide now;

    public TideNow(@NonNull Tide previous, @NonNull Tide next, @NonNull Tide now) {
        this.previous = previous;
        this.next = next;
        this.now = now;
    }

    @NonNull
    public Tide getPrevious() {
        return previous;
    }

    @NonNull
    public Tide getNext() {
        return next;
    }

    @NonNull
    public Tide getNow() {
        return now;
    }

    /**
     * Look for previous tide in list.
     * List is sorted in ascending order.
     * Returns null if next is null or in position 0.
     */
    private static Tide getPrevious(@NonNull List<Tide> tides, Tide next) {
        int index = next == null ? 0 : tides.indexOf(next);
        return index == 0 ? null : tides.get(index - 1);
    }

    /**
     * Walk list of tides looking for first in the future.
     * List is sorted in ascending order.
     * Returns null if no such tide found.
     */
    private static Tide getNext(@NonNull List<Tide> tides) {
        long now = System.currentTimeMillis();
        for (int i=0; i<tides.size(); i++) {
            Tide tide = tides.get(i);
            if (now < tide.getTime()) {
                return tide;
            }
        }

        return null;
    }

    /**
     * Compute current tide prediction.
     * List is sorted in ascending order.
     */
    public static TideNow newInstance(@NonNull List<Tide> tides) {
        Tide next = getNext(tides);
        if (next == null) return null;

        Tide prev = getPrevious(tides, next);
        if (prev == null) return null;

        long now = System.currentTimeMillis();
        double range = next.getLevel() - prev.getLevel();
        double levelPercent = TideInterpolation.level(prev.getTime(), next.getTime(), now);
        double level = prev.getLevel() + range * levelPercent;
        return new TideNow(prev, next, new Tide(now, level, prev.isHigh()));
    }

}
