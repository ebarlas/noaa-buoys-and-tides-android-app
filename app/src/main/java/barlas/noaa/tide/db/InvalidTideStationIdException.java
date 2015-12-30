package barlas.noaa.tide.db;

/**
 * {@link RuntimeException} thrown when an invalid tide station ID is encountered.
 */
public class InvalidTideStationIdException extends RuntimeException {

    public InvalidTideStationIdException(String buoyId) {
        super("Invalid tide station: " + buoyId);
    }

}
