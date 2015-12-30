package barlas.noaa.tide.db.sql;

import android.support.annotation.NonNull;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import barlas.noaa.function.Callback;
import barlas.noaa.function.CallbackRunnable;
import barlas.noaa.tide.db.AsyncTideDb;
import barlas.noaa.tide.db.TideConfiguration;
import barlas.noaa.tide.db.TideDb;

public class SqlAsyncTideDb extends SqlTideDb implements TideDb, AsyncTideDb {

    @NonNull
    private final ExecutorService executorService;

    public SqlAsyncTideDb(SqlTideDbHelper dbHelper) {
        super(dbHelper);
        executorService = Executors.newSingleThreadExecutor();
    }

    @NonNull
    @Override
    public Future<?> updateConfiguration(@NonNull final TideConfiguration configuration, @NonNull Callback<Void> callback) {
        return executorService.submit(new CallbackRunnable(new Runnable() {
            @Override
            public void run() {
                updateConfiguration(configuration);
            }
        }, callback));
    }
}
