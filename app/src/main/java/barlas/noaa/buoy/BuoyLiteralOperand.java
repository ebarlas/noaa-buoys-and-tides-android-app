package barlas.noaa.buoy;

import android.support.annotation.NonNull;

import java.io.Serializable;
import java.util.List;

/**
 * Buoy literal operand that simply houses a double value.
 */
public class BuoyLiteralOperand implements BuoyOperand, Serializable {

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
