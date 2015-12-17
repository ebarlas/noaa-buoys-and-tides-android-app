package barlas.noaa.buoy.expression;

import java.util.List;

/**
 * Simple aggregate functions for buoy metrics.
 */
public enum BuoyFunction {
    MIN,
    MAX,
    AVERAGE;

    public double evaluate(List<Double> values) {
        switch (this) {
            case MIN: return min(values);
            case MAX: return max(values);
            default: return average(values);
        }
    }

    public static double average(List<Double> values) {
        double sum = 0;
        for (double value : values) {
            sum += value;
        }
        return sum / values.size();
    }

    public static double min(List<Double> values) {
        double min = Double.MAX_VALUE;
        for (double value : values) {
            if (value < min) {
                min = value;
            }
        }
        return min;
    }

    public static double max(List<Double> values) {
        double max = Double.MIN_VALUE;
        for (double value : values) {
            if (value > max) {
                max = value;
            }
        }
        return max;
    }
}
