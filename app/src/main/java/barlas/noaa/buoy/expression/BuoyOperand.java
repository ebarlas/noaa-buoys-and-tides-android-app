package barlas.noaa.buoy.expression;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import java.util.List;

import barlas.noaa.buoy.BuoyObservation;

/**
 * Buoy operand that can be evaluated to extract a number for comparison.
 * However, {@link BuoyOperand#evaluate} may produce null if evaluation
 * isn't possible (due to insufficient {@link BuoyObservation} data, for example).
 */
public interface BuoyOperand {

    /**
     * Evaluate this operand.
     */
    @Nullable Double evaluate(@NonNull List<BuoyObservation> observations);

}
