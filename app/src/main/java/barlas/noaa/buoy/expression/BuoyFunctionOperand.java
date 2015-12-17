package barlas.noaa.buoy.expression;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import barlas.noaa.buoy.BuoyMetric;
import barlas.noaa.buoy.BuoyObservation;

/**
 * Buoy function operand that executes an aggregate function over a range
 * of {@link BuoyObservation} values for a particular {@link BuoyMetric}. The range is defined by
 * the 'from' and 'to' properties.  From is the starting index (exclusive) and to is the ending
 * index (inclusive).  From is always greater than to.  To is non-negative.
 */
public class BuoyFunctionOperand implements BuoyOperand {

    @NonNull
    private final BuoyMetric metric;
    @NonNull
    private final BuoyFunction function;
    private final int from;
    private final int to;

    public BuoyFunctionOperand(@NonNull BuoyMetric metric, @NonNull BuoyFunction function, int from, int to) {
        this.metric = metric;
        this.function = function;
        this.from = from;
        this.to = to;
    }

    @NonNull
    public BuoyMetric getMetric() {
        return metric;
    }

    @NonNull
    public BuoyFunction getFunction() {
        return function;
    }

    public int getFrom() {
        return from;
    }

    public int getTo() {
        return to;
    }

    @Override
    @Nullable
    public Double evaluate(@NonNull List<BuoyObservation> observations) {
        List<Double> values = new ArrayList<>();

        int size = observations.size();
        if (from > size) {
            return null;
        }

        for (int i = from - 1; i >= to; i--) {
            Double value = metric.eval(observations.get(i));
            if (value != null) {
                values.add(value);
            }
        }

        return values.isEmpty() ? null : function.evaluate(values);
    }

    @Override
    public boolean equals(Object obj) {
        BuoyFunctionOperand operand;
        return obj != null && obj instanceof BuoyFunctionOperand
                && (operand = ((BuoyFunctionOperand) obj)).metric == metric
                && operand.function == function
                && operand.from == from
                && operand.to == to;
    }
}
