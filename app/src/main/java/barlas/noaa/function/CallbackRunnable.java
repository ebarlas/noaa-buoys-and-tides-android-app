package barlas.noaa.function;

import android.support.annotation.NonNull;

/**
 * Utility for constructing a {@link Runnable} from a {@link Runnable} and a {@link Callback}.
 */
public class CallbackRunnable implements Runnable {
    @NonNull
    private final Runnable runnable;
    @NonNull
    private final Callback<Void> callback;

    public CallbackRunnable(@NonNull Runnable runnable, @NonNull Callback<Void> callback) {
        this.runnable = runnable;
        this.callback = callback;
    }

    @Override
    public void run() {
        try {
            runnable.run();
            callback.onSuccess(null);
        } catch (Throwable t) {
            callback.onError(t);
        }
    }
}
