package barlas.noaa.android.activity;

public class TideLevel {

    private final long time;
    private final double level;

    public TideLevel(long time, double level) {
        this.time = time;
        this.level = level;
    }

    public long getTime() {
        return time;
    }

    public double getLevel() {
        return level;
    }

}
