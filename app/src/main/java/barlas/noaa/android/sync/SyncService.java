package barlas.noaa.android.sync;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

import barlas.noaa.android.application.RegistryApplication;

/**
 * Define a Service that returns an IBinder for the sync adapter class, allowing the sync
 * adapter framework to call onPerformSync().
 * http://developer.android.com/training/sync-adapters/creating-sync-adapter.html
 */
public class SyncService extends Service {
    private SyncAdapter syncAdapter;

    @Override
    public void onCreate() {
        syncAdapter = ((RegistryApplication) getApplication()).registry().getSyncAdapter();
    }

    /**
     * Return an object that allows the system to invoke the sync adapter.
     */
    @Override
    public IBinder onBind(Intent intent) {
        /*
         * Get the object that allows external processes
         * to call onPerformSync(). The object is created
         * in the base class code when the SyncAdapter
         * constructors call super()
         */
        return syncAdapter.getSyncAdapterBinder();
    }
}
