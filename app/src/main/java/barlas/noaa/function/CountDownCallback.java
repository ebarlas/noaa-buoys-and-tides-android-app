package barlas.noaa.function;

import java.util.concurrent.atomic.AtomicInteger;

public abstract class CountDownCallback<T> implements Callback<T> {

    private final AtomicInteger countDown;

    public CountDownCallback(int countDown) {
        this(new AtomicInteger(countDown));
    }

    public CountDownCallback(AtomicInteger countDown) {
        this.countDown = countDown;
    }

    @Override
    public void onSuccess(T t) {
        onSuccess(t, countDown.decrementAndGet() == 0);
    }

    protected abstract void onSuccess(T t, boolean done);

}
