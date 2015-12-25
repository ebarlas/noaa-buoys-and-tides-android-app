package barlas.noaa.android.registry.impl;

import android.content.Context;
import android.support.annotation.NonNull;

import barlas.noaa.android.registry.Registry;
import barlas.noaa.android.sync.SyncAdapter;
import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.client.BuoyClient;
import barlas.noaa.buoy.client.http.HttpBuoyClient;
import barlas.noaa.buoy.db.BuoyDb;
import barlas.noaa.buoy.db.sql.SqlBuoyDb;
import barlas.noaa.buoy.db.sql.SqlBuoyDbHelper;
import barlas.noaa.buoy.expression.db.BuoyExpressionDb;
import barlas.noaa.buoy.expression.db.sql.SqlBuoyExpressionDb;
import barlas.noaa.buoy.expression.db.sql.SqlBuoyExpressionDbHelper;
import barlas.noaa.buoy.repository.BuoyRepository;
import barlas.noaa.buoy.repository.memory.InMemoryBuoyRepository;
import barlas.noaa.buoy.task.BuoyObservable;
import barlas.noaa.buoy.task.BuoyTask;
import barlas.noaa.buoy.task.impl.BuoyTaskImpl;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.impl.LoggerImpl;

public class RegistryImpl implements Registry {

    private static final Buoy[] buoys = {
            new Buoy("46013", "Bodega Bay", 38.242, -123.301)
    };

    @NonNull
    private final Logger logger;
    @NonNull
    private final SyncAdapter syncAdapter;
    @NonNull
    private final BuoyClient buoyClient;
    @NonNull
    private final BuoyTask buoyTask;
    @NonNull
    private final BuoyObservable buoyObservable;
    @NonNull
    private final BuoyRepository buoyRepository;
    @NonNull
    private final BuoyDb buoyDb;
    @NonNull
    private final BuoyExpressionDb buoyExpressionDb;

    public RegistryImpl(@NonNull Context context) {
        logger = new LoggerImpl(context, 25);
        buoyRepository = new InMemoryBuoyRepository(buoys);
        buoyClient = new HttpBuoyClient();
        buoyDb = new SqlBuoyDb(new SqlBuoyDbHelper(context));
        buoyExpressionDb = new SqlBuoyExpressionDb(new SqlBuoyExpressionDbHelper(context));
        buoyTask = new BuoyTaskImpl(context, logger, buoyRepository, buoyDb, buoyClient);
        buoyObservable = (BuoyObservable) buoyTask;
        syncAdapter = new SyncAdapter(context, true, logger, buoyTask);
    }

    @NonNull
    @Override
    public Logger getLogger() {
        return logger;
    }

    @Override
    @NonNull
    public SyncAdapter getSyncAdapter() {
        return syncAdapter;
    }

    @NonNull
    @Override
    public BuoyTask getBuoyTask() {
        return buoyTask;
    }

    @NonNull
    @Override
    public BuoyObservable getBuoyObservable() {
        return buoyObservable;
    }

    @NonNull
    @Override
    public BuoyRepository getBuoyRepository() {
        return buoyRepository;
    }

    @NonNull
    @Override
    public BuoyDb getBuoyDb() {
        return buoyDb;
    }

    @NonNull
    @Override
    public BuoyExpressionDb getBuoyExpressionDb() {
        return buoyExpressionDb;
    }
}
