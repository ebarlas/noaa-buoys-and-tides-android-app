package barlas.noaa.android.application;

import android.app.Application;
import android.support.annotation.NonNull;

import barlas.noaa.android.sync.SyncAdapter;
import barlas.noaa.android.sync.SyncAdapterLocator;
import barlas.noaa.buoy.client.BuoyClient;
import barlas.noaa.buoy.client.http.HttpBuoyClient;
import barlas.noaa.buoy.db.AsyncBuoyDb;
import barlas.noaa.buoy.db.BuoyDb;
import barlas.noaa.buoy.db.BuoyDbLocator;
import barlas.noaa.buoy.db.sql.SqlAsyncBuoyDb;
import barlas.noaa.buoy.db.sql.SqlBuoyDbHelper;
import barlas.noaa.buoy.task.BuoyTask;
import barlas.noaa.buoy.task.BuoyTaskLocator;
import barlas.noaa.buoy.task.impl.BuoyTaskImpl;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;
import barlas.noaa.logger.impl.LoggerImpl;

public class LocatorApplication extends Application implements SyncAdapterLocator, BuoyDbLocator, BuoyTaskLocator, LoggerLocator {

    private Logger logger;
    private SyncAdapter syncAdapter;
    private BuoyClient buoyClient;
    private BuoyTask buoyTask;
    private BuoyDb buoyDb;
    private AsyncBuoyDb asyncBuoyDb;

    @Override
    public void onCreate() {
        super.onCreate();

        logger = new LoggerImpl(this, 25);
        buoyClient = new HttpBuoyClient();
        SqlAsyncBuoyDb buoyDb = new SqlAsyncBuoyDb(new SqlBuoyDbHelper(this));
        this.buoyDb = buoyDb;
        this.asyncBuoyDb = buoyDb;
        buoyTask = new BuoyTaskImpl(this, logger, buoyDb, buoyClient);
        syncAdapter = new SyncAdapter(this, true, logger, buoyTask);
    }


    @NonNull
    @Override
    public Logger logger() {
        return logger;
    }

    @Override
    @NonNull
    public SyncAdapter syncAdapter() {
        return syncAdapter;
    }

    @NonNull
    @Override
    public BuoyTask buoyTask() {
        return buoyTask;
    }

    @NonNull
    @Override
    public BuoyDb buoyDb() {
        return buoyDb;
    }

    @NonNull
    @Override
    public AsyncBuoyDb asyncBuoyDb() {
        return asyncBuoyDb;
    }
}
