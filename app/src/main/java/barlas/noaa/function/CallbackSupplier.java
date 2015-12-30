package barlas.noaa.function;

import android.support.annotation.NonNull;

/**
 * Utility for constructing a {@link Runnable} from a {@link Supplier} and a {@link Callback}.
 */
public class CallbackSupplier<T> implements Runnable {
    @NonNull
    private final Supplier<T> supplier;
    @NonNull
    private final Callback<T> callback;

    public CallbackSupplier(@NonNull Supplier<T> supplier, @NonNull Callback<T> callback) {
        this.supplier = supplier;
        this.callback = callback;
    }

    @Override
    public void run() {
        try {
            T val = supplier.get();
            callback.onSuccess(val);
        } catch (Throwable t) {
            callback.onError(t);
        }
    }
}
