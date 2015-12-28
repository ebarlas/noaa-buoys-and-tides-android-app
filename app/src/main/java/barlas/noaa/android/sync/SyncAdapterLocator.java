package barlas.noaa.android.sync;

import android.support.annotation.NonNull;

/**
 * Locator interface for {@link SyncAdapter}.
 */
public interface SyncAdapterLocator {

    /**
     * Get {@link SyncAdapter} component.
     */
    @NonNull
    SyncAdapter syncAdapter();

}
