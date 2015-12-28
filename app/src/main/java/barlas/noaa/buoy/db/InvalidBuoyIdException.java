package barlas.noaa.buoy.db;

/**
 * {@link RuntimeException} thrown when an invalid buoy ID is encountered.
 */
public class InvalidBuoyIdException extends RuntimeException {

    public InvalidBuoyIdException(String buoyId) {
        super("Invalid buoy: " + buoyId);
    }

}
