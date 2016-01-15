package barlas.noaa.task;

import android.support.annotation.NonNull;

public interface TaskListener {

    void onStart();

    void onProgress(@NonNull String value);

    void onComplete();

    void onError();

}
