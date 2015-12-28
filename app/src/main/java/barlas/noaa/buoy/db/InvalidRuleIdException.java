package barlas.noaa.buoy.db;

/**
 * {@link RuntimeException} thrown when an invalid rule ID is encountered.
 */
public class InvalidRuleIdException extends RuntimeException {

    public InvalidRuleIdException(long ruleId) {
        super("Invalid rule: " + ruleId);
    }

}
