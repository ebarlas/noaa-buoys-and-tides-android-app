package barlas.noaa.function;

/**
 * Generic callback interface
 * @param <T> type to consume
 */
public interface Callback<T> {

    /**
     * Success value.
     */
    void onSuccess(T t);

    /**
     * Error {@link Throwable}.
     */
    void onError(Throwable t);

}
