package barlas.noaa.android.application;

import android.app.Application;
import android.support.annotation.NonNull;

import barlas.noaa.android.registry.Registry;
import barlas.noaa.android.registry.impl.RegistryImpl;

public class RegistryApplication extends Application {

    private Registry registry;

    @Override
    public void onCreate() {
        super.onCreate();
        registry = new RegistryImpl(this);
    }

    @NonNull
    public Registry registry() {
        return registry;
    }
}
