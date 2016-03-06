package barlas.noaa.function;

import barlas.noaa.logger.Logger;

/**
 * Abstract parent {@link Callback} that provides exception logging.
 */
public abstract class AbstractCallback<T> implements Callback<T> {

    private final Logger logger;

    public AbstractCallback(Logger logger) {
        this.logger = logger;
    }

    @Override
    public void onError(Throwable t) {
        logger.error("unexpected exception occurred", t);
    }

}
