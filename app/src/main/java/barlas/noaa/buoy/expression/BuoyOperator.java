package barlas.noaa.buoy.expression;

/**
 * Simple numeric comparison operators for comparing buoy metrics.
 */
public enum BuoyOperator {
    LESS_THAN,
    LESS_THAN_EQUALS,
    GREATER_THAN,
    GREATER_THAN_EQUALS,
    EQUALS;

    public boolean eval(double left, double right) {
        switch (this) {
            case LESS_THAN: return left < right;
            case LESS_THAN_EQUALS: return left <= right;
            case GREATER_THAN: return left > right;
            case GREATER_THAN_EQUALS: return left >= right;
            case EQUALS: return left == right;
            default: return false;
        }
    }
}
