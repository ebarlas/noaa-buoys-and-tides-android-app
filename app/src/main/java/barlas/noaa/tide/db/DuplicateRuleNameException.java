package barlas.noaa.tide.db;

/**
 * {@link RuntimeException} thrown when a duplicate rule name is encountered.
 */
public class DuplicateRuleNameException extends RuntimeException {

    public DuplicateRuleNameException(String name) {
        super("Duplicate rule: " + name);
    }

}
