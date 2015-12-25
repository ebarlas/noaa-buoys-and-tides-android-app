package barlas.noaa.android.sync;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

/**
 * A bound Service that instantiates the authenticator when started.
 * http://developer.android.com/training/sync-adapters/creating-authenticator.html
 */
public class StubAuthenticatorService extends Service {
    // Instance field that stores the authenticator object
    private StubAuthenticator authenticator;

    @Override
    public void onCreate() {
        // Create a new authenticator object
        authenticator = new StubAuthenticator(this);
    }

    /*
     * When the system binds to this Service to make the RPC call
     * return the authenticator's IBinder.
     */
    @Override
    public IBinder onBind(Intent intent) {
        return authenticator.getIBinder();
    }
}
