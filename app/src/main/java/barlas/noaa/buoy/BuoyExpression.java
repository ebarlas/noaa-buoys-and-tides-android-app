package barlas.noaa.buoy;

import android.support.annotation.NonNull;

import java.io.Serializable;
import java.util.List;

/**
 * A buoy expression is composed of an operator and two operands.
 */
public class BuoyExpression implements Serializable {

    @NonNull
    private final BuoyOperator operator;
    @NonNull
    private final BuoyOperand left;
    @NonNull
    private final BuoyOperand right;

    public BuoyExpression(@NonNull BuoyOperator operator, @NonNull BuoyOperand left, @NonNull BuoyOperand right) {
        this.operator = operator;
        this.left = left;
        this.right = right;
    }

    @NonNull
    public BuoyOperator getOperator() {
        return operator;
    }

    @NonNull
    public BuoyOperand getLeft() {
        return left;
    }

    @NonNull
    public BuoyOperand getRight() {
        return right;
    }

    public boolean evaluate(@NonNull List<BuoyObservation> observations) {
        Double leftVal = left.evaluate(observations);
        Double rightVal = right.evaluate(observations);
        return leftVal != null && rightVal != null && operator.eval(leftVal, rightVal);
    }

    @Override
    public boolean equals(Object obj) {
        BuoyExpression expression;
        return obj != null && obj instanceof BuoyExpression
                && (expression = ((BuoyExpression) obj)).operator == operator
                && expression.left.equals(left)
                && expression.right.equals(right);
    }
}
