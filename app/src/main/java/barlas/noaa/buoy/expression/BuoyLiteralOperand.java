package barlas.noaa.buoy.expression;

import android.support.annotation.NonNull;

import java.util.List;

import barlas.noaa.buoy.BuoyObservation;

/**
 * Buoy literal operand that simply houses a double value.
 */
public class BuoyLiteralOperand implements BuoyOperand {

    private final double literal;

    public BuoyLiteralOperand(double literal) {
        this.literal = literal;
    }

    public double getLiteral() {
        return literal;
    }

    @Override
    public Double evaluate(@NonNull List<BuoyObservation> observations) {
        return literal;
    }

    @Override
    public boolean equals(Object obj) {
        return obj != null && obj instanceof BuoyLiteralOperand && ((BuoyLiteralOperand) obj).literal == literal;
    }
}
