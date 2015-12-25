package barlas.noaa.logger;

import android.support.annotation.NonNull;

import java.util.List;

/**
 * Logger interface.
 */
public interface Logger {

    /**
     * Log message at DEBUG level.
     */
    void debug(@NonNull String message);

    /**
     * Log message at INFO level.
     */
    void info(@NonNull String message);

    /**
     * Log message at WARN level.
     */
    void warn(@NonNull String message);

    /**
     * Log message at ERROR level.
     */
    void error(@NonNull String message);

    /**
     * Log message at ERROR level with stacktrace.
     */
    void error(@NonNull String message, @NonNull Throwable t);

    /**
     * Query recent log messages.
     */
    @NonNull List<String> logs();

}
