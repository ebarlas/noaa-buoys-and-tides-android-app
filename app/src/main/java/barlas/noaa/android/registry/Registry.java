package barlas.noaa.android.registry;

import android.support.annotation.NonNull;

import barlas.noaa.android.sync.SyncAdapter;
import barlas.noaa.buoy.db.BuoyDb;
import barlas.noaa.buoy.expression.db.BuoyExpressionDb;
import barlas.noaa.buoy.repository.BuoyRepository;
import barlas.noaa.buoy.task.BuoyObservable;
import barlas.noaa.buoy.task.BuoyTask;
import barlas.noaa.logger.Logger;

/**
 * Registry of application components.
 */
public interface Registry {

    /**
     * Get {@link Logger} component.
     */
    @NonNull
    Logger getLogger();

    /**
     * Get {@link SyncAdapter} component.
     */
    @NonNull
    SyncAdapter getSyncAdapter();

    /**
     * Get {@link BuoyTask} component.
     */
    @NonNull
    BuoyTask getBuoyTask();

    /**
     * Get {@link BuoyObservable} component.
     */
    @NonNull
    BuoyObservable getBuoyObservable();

    /**
     * Get {@link BuoyRepository} component.
     */
    @NonNull
    BuoyRepository getBuoyRepository();

    /**
     * Get {@link BuoyDb} component.
     */
    @NonNull
    BuoyDb getBuoyDb();

    /**
     * Get {@link BuoyExpressionDb} component.
     */
    @NonNull
    BuoyExpressionDb getBuoyExpressionDb();

}
