package barlas.noaa.android.activity;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.content.ContentResolver;
import android.support.v7.app.ActionBarActivity;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.TextView;

import java.util.List;
import java.util.concurrent.TimeUnit;

import barlas.noaa.R;
import barlas.noaa.android.application.RegistryApplication;
import barlas.noaa.android.registry.Registry;
import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.repository.BuoyRepository;
import barlas.noaa.buoy.task.BuoyTask;
import barlas.noaa.logger.Logger;

public class TestActivity extends ActionBarActivity {

    // Content provider authority
    public static final String AUTHORITY = "barlas.noaa.provider";

    // Account
    public static final String ACCOUNT = "barlas.noaa";

    // Sync interval constants
    public static final long SYNC_INTERVAL = TimeUnit.MINUTES.toSeconds(60);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_test);

        RegistryApplication application = (RegistryApplication) getApplication();
        Registry registry = application.registry();
        Logger logger = registry.getLogger();
        logger.info("TestActivity onCreate");

        BuoyRepository buoyRepository = registry.getBuoyRepository();
        List<Buoy> buoys = buoyRepository.getBuoys();

        BuoyTask buoyTask = registry.getBuoyTask();
        for (Buoy buoy : buoys) {
            buoyTask.enable(buoy);
        }

        buoyTask.start();

        TextView textView = (TextView) findViewById(R.id.text);
        textView.setText(TextUtils.join("\n", logger.logs()));

        Account account = new Account(ACCOUNT, ACCOUNT);
        AccountManager accountManager = (AccountManager) this.getSystemService(ACCOUNT_SERVICE);
        accountManager.addAccountExplicitly(account, null, null);

        ContentResolver.setSyncAutomatically(account, AUTHORITY, true);
        ContentResolver.addPeriodicSync(account, AUTHORITY, Bundle.EMPTY, SYNC_INTERVAL);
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
