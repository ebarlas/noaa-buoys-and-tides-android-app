package barlas.noaa.android.activity;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.content.ContentResolver;
import android.os.Bundle;
import android.support.v7.app.AppCompatActivity;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.TextView;

import java.util.concurrent.TimeUnit;

import barlas.noaa.R;
import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyConfiguration;
import barlas.noaa.buoy.Buoys;
import barlas.noaa.buoy.db.AsyncBuoyDb;
import barlas.noaa.buoy.db.BuoyDbLocator;
import barlas.noaa.buoy.task.BuoyTask;
import barlas.noaa.buoy.task.BuoyTaskLocator;
import barlas.noaa.function.Callback;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;
import barlas.noaa.tide.TideStation;
import barlas.noaa.tide.TideStations;
import barlas.noaa.tide.db.AsyncTideDb;
import barlas.noaa.tide.db.TideConfiguration;
import barlas.noaa.tide.db.TideDbLocator;
import barlas.noaa.tide.task.TideTask;
import barlas.noaa.tide.task.TideTaskLocator;

public class TestActivity extends AppCompatActivity {

    // Content provider authority
    public static final String AUTHORITY = "barlas.noaa.provider";

    // Account
    public static final String ACCOUNT = "barlas.noaa";

    // Sync interval constants
    public static final long SYNC_INTERVAL = TimeUnit.MINUTES.toSeconds(60);

    private Runnable observer;
    private BuoyTask buoyTask;
    private TideTask tideTask;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_test);

        final TextView textView = (TextView) findViewById(R.id.text);

        final Logger logger = ((LoggerLocator) getApplication()).logger();
        logger.info("TestActivity onCreate");

        observer = new Runnable() {
            @Override
            public void run() {
                textView.setText(TextUtils.join("\n", logger.logs()));
            }
        };

        AsyncBuoyDb buoyDb = ((BuoyDbLocator) getApplication()).asyncBuoyDb();
        buoyTask = ((BuoyTaskLocator) getApplication()).buoyTask();
        buoyTask.register(observer);

        AsyncTideDb tideDb = ((TideDbLocator) getApplication()).asyncTideDb();
        tideTask = ((TideTaskLocator) getApplication()).tideTask();
        tideTask.register(observer);

        Buoy buoy = Buoys.getBuoys().get(0);
        TideStation tideStation = TideStations.getTideStations().get(0);

        Callback<Void> buoyCallback = new Callback<Void>() {
            @Override
            public void onSuccess(Void aVoid) {
                buoyTask.start();
            }

            @Override
            public void onError(Throwable t) {
                logger.error("unexpected error occurred", t);
            }
        };

        Callback<Void> tideCallback = new Callback<Void>() {
            @Override
            public void onSuccess(Void aVoid) {
                tideTask.start();
            }

            @Override
            public void onError(Throwable t) {
                logger.error("unexpected error occurred", t);
            }
        };

        buoyDb.updateConfiguration(new BuoyConfiguration(buoy.getId(), true), buoyCallback);
        tideDb.updateConfiguration(new TideConfiguration(tideStation.getId(), true, false, false), tideCallback);

        Account account = new Account(ACCOUNT, ACCOUNT);
        AccountManager accountManager = (AccountManager) this.getSystemService(ACCOUNT_SERVICE);
        accountManager.addAccountExplicitly(account, null, null);

        ContentResolver.setSyncAutomatically(account, AUTHORITY, true);
        ContentResolver.addPeriodicSync(account, AUTHORITY, Bundle.EMPTY, SYNC_INTERVAL);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        buoyTask.unregister(observer);
        tideTask.unregister(observer);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Inflate the menu; this adds items to the action bar if it is present.
        getMenuInflater().inflate(R.menu.menu_test, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        // Handle action bar item clicks here. The action bar will
        // automatically handle clicks on the Home/Up button, so long
        // as you specify a parent activity in AndroidManifest.xml.
        int id = item.getItemId();

        //noinspection SimplifiableIfStatement
        if (id == R.id.action_settings) {
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

}
