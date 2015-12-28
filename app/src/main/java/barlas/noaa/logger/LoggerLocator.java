package barlas.noaa.logger;

import android.support.annotation.NonNull;

public interface LoggerLocator {

    /**
     * Get {@link Logger} component.
     */
    @NonNull
    Logger logger();

}
