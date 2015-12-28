package barlas.noaa.function;

/**
 * Generic supplier interface
 * @param <T> type to supply
 */
public interface Supplier<T> {

    /**
     * Supply value.
     */
    T get();

}
