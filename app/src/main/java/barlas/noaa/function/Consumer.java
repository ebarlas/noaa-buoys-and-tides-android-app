package barlas.noaa.function;

/**
 * Generic consumer interface
 * @param <T> type to consume
 */
public interface Consumer<T> {

    /**
     * Accept value for consumption.
     */
    void accept(T t);

}
