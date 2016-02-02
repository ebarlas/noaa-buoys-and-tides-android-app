package barlas.noaa.android.sync;

import android.accounts.Account;
import android.content.AbstractThreadedSyncAdapter;
import android.content.ContentProviderClient;
import android.content.Context;
import android.content.SyncResult;
import android.os.Bundle;
import android.support.annotation.NonNull;

import java.util.concurrent.Future;

import barlas.noaa.buoy.task.BuoyTask;
import barlas.noaa.logger.Logger;
import barlas.noaa.tide.task.TideTask;

public class SyncAdapter extends AbstractThreadedSyncAdapter {

    @NonNull
    private final Logger logger;
    @NonNull
    private final BuoyTask buoyTask;
    @NonNull
    private final TideTask tideTask;

    public SyncAdapter(@NonNull Context context, boolean autoInitialize, @NonNull Logger logger, @NonNull BuoyTask buoyTask, @NonNull TideTask tideTask) {
        super(context, autoInitialize);
        this.logger = logger;
        this.buoyTask = buoyTask;
        this.tideTask = tideTask;
    }

    @Override
    public void onPerformSync(Account account, Bundle extras, String authority, ContentProviderClient provider, SyncResult syncResult) {
        logger.info("sync adapter fired");

        try {
            Future<?> buoyFuture = buoyTask.start("SyncAdapter");
            Future<?> tideFuture = tideTask.start("SyncAdapter");
            buoyFuture.get();
            tideFuture.get();
        } catch (Exception e) {
            logger.error("sync adapter error occurred", e);
        }
    }

}
