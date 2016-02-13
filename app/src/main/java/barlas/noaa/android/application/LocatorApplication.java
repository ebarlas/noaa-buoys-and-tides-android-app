package barlas.noaa.android.application;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.app.Application;
import android.content.ContentResolver;
import android.os.Bundle;
import android.support.annotation.NonNull;

import java.util.concurrent.TimeUnit;

import barlas.noaa.android.activity.BuoyListActivity;
import barlas.noaa.android.activity.TideListActivity;
import barlas.noaa.android.sync.SyncAdapter;
import barlas.noaa.android.sync.SyncAdapterLocator;
import barlas.noaa.buoy.client.BuoyClient;
import barlas.noaa.buoy.client.http.HttpBuoyClient;
import barlas.noaa.buoy.db.AsyncBuoyDb;
import barlas.noaa.buoy.db.BuoyDb;
import barlas.noaa.buoy.db.BuoyDbLocator;
import barlas.noaa.buoy.db.sql.SqlAsyncBuoyDb;
import barlas.noaa.buoy.db.sql.SqlBuoyDbHelper;
import barlas.noaa.buoy.notification.BuoyNotificationManager;
import barlas.noaa.buoy.notification.impl.BuoyNotificationManagerImpl;
import barlas.noaa.buoy.task.BuoyTask;
import barlas.noaa.buoy.task.BuoyTaskLocator;
import barlas.noaa.gps.LocationService;
import barlas.noaa.gps.LocationServiceLocator;
import barlas.noaa.gps.impl.LocationServiceImpl;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;
import barlas.noaa.logger.impl.LoggerImpl;
import barlas.noaa.settings.SettingsManager;
import barlas.noaa.settings.SettingsManagerLocator;
import barlas.noaa.settings.impl.SettingsManagerImpl;
import barlas.noaa.tide.client.TideClient;
import barlas.noaa.tide.client.http.HttpTideClient;
import barlas.noaa.tide.db.AsyncTideDb;
import barlas.noaa.tide.db.TideDb;
import barlas.noaa.tide.db.TideDbLocator;
import barlas.noaa.tide.db.sql.SqlAsyncTideDb;
import barlas.noaa.tide.db.sql.SqlTideDbHelper;
import barlas.noaa.tide.notification.TideNotificationManager;
import barlas.noaa.tide.notification.TideNotificationManagerLocator;
import barlas.noaa.tide.notification.TideNotificationScheduler;
import barlas.noaa.tide.notification.impl.TideNotificationManagerImpl;
import barlas.noaa.tide.notification.impl.TideNotificationSchedulerImpl;
import barlas.noaa.tide.task.TideTask;
import barlas.noaa.tide.task.TideTaskLocator;

public class LocatorApplication extends Application implements SyncAdapterLocator, BuoyDbLocator, BuoyTaskLocator, LoggerLocator, TideDbLocator, TideTaskLocator, LocationServiceLocator, SettingsManagerLocator, TideNotificationManagerLocator {

    // Content provider authority
    public static final String AUTHORITY = "barlas.noaa.provider";

    // Account
    public static final String ACCOUNT = "barlas.noaa";

    // Sync interval constants
    public static final long SYNC_INTERVAL = TimeUnit.MINUTES.toSeconds(60);

    private Logger logger;
    private SyncAdapter syncAdapter;
    private BuoyClient buoyClient;
    private BuoyTask buoyTask;
    private BuoyDb buoyDb;
    private AsyncBuoyDb asyncBuoyDb;
    private TideClient tideClient;
    private TideTask tideTask;
    private TideDb tideDb;
    private AsyncTideDb asyncTideDb;
    private LocationService locationService;
    private SettingsManager settingsManager;
    private BuoyNotificationManager buoyNotificationManager;
    private TideNotificationManager tideNotificationManager;
    private TideNotificationScheduler tideNotificationScheduler;

    @Override
    public void onCreate() {
        super.onCreate();

        logger = new LoggerImpl(this, 125);
        buoyClient = new HttpBuoyClient();
        SqlAsyncBuoyDb buoyDb = new SqlAsyncBuoyDb(new SqlBuoyDbHelper(this));
        this.buoyDb = buoyDb;
        this.asyncBuoyDb = buoyDb;
        settingsManager = new SettingsManagerImpl(this);
        buoyNotificationManager = new BuoyNotificationManagerImpl(this, logger, settingsManager, BuoyListActivity.class);
        tideNotificationManager = new TideNotificationManagerImpl(this, logger, settingsManager, TideListActivity.class);
        buoyTask = new BuoyTask(this, logger, buoyDb, buoyClient, buoyNotificationManager);
        tideClient = new HttpTideClient();
        SqlAsyncTideDb tideDb = new SqlAsyncTideDb(new SqlTideDbHelper(this));
        this.tideDb = tideDb;
        this.asyncTideDb = tideDb;
        tideNotificationScheduler = new TideNotificationSchedulerImpl(tideDb, tideNotificationManager);
        tideTask = new TideTask(this, logger(), tideDb, tideClient, tideNotificationScheduler);
        syncAdapter = new SyncAdapter(this, true, logger, buoyTask, tideTask);
        locationService = new LocationServiceImpl(this);

        configureSyncAdapter();
    }

    private void configureSyncAdapter() {
        Account account = new Account(ACCOUNT, ACCOUNT);
        AccountManager accountManager = (AccountManager) getSystemService(ACCOUNT_SERVICE);
        accountManager.addAccountExplicitly(account, null, null);
        ContentResolver.setSyncAutomatically(account, AUTHORITY, true);
        ContentResolver.addPeriodicSync(account, AUTHORITY, Bundle.EMPTY, SYNC_INTERVAL);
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

    @NonNull
    @Override
    public TideDb tideDb() {
        return tideDb;
    }

    @NonNull
    @Override
    public AsyncTideDb asyncTideDb() {
        return asyncTideDb;
    }

    @NonNull
    @Override
    public TideTask tideTask() {
        return tideTask;
    }

    @NonNull
    @Override
    public LocationService locationService() {
        return locationService;
    }

    @NonNull
    @Override
    public SettingsManager settingsManager() {
        return settingsManager;
    }

    @NonNull
    @Override
    public TideNotificationManager tideNotificationManager() {
        return tideNotificationManager;
    }
}
