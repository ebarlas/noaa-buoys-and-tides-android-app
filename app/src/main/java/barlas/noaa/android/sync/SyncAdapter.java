package barlas.noaa.android.sync;

import android.accounts.Account;
import android.content.AbstractThreadedSyncAdapter;
import android.content.ContentProviderClient;
import android.content.Context;
import android.content.SyncResult;
import android.os.Bundle;
import android.support.annotation.NonNull;

import barlas.noaa.buoy.task.BuoyTask;
import barlas.noaa.logger.Logger;

public class SyncAdapter extends AbstractThreadedSyncAdapter {

    @NonNull
    private final Logger logger;
    @NonNull
    private final BuoyTask buoyTask;

    public SyncAdapter(@NonNull Context context, boolean autoInitialize, @NonNull Logger logger, @NonNull BuoyTask buoyTask) {
        super(context, autoInitialize);
        this.logger = logger;
        this.buoyTask = buoyTask;
    }

    @Override
    public void onPerformSync(Account account, Bundle extras, String authority, ContentProviderClient provider, SyncResult syncResult) {
        logger.info("sync adapter fired");

        try {
            buoyTask.start().get();
        } catch (Exception e) {
            logger.error("sync adapter error occurred", e);
        }
    }

}
