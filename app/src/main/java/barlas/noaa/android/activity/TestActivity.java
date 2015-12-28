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

import java.util.Collections;
import java.util.concurrent.TimeUnit;

import barlas.noaa.R;
import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyConfiguration;
import barlas.noaa.buoy.BuoyExpression;
import barlas.noaa.buoy.BuoyFunction;
import barlas.noaa.buoy.BuoyFunctionOperand;
import barlas.noaa.buoy.BuoyLiteralOperand;
import barlas.noaa.buoy.BuoyMetric;
import barlas.noaa.buoy.BuoyOperator;
import barlas.noaa.buoy.Buoys;
import barlas.noaa.buoy.db.AsyncBuoyDb;
import barlas.noaa.buoy.db.BuoyDbLocator;
import barlas.noaa.buoy.task.BuoyTask;
import barlas.noaa.buoy.task.BuoyTaskLocator;
import barlas.noaa.function.Callback;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;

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

        final Logger logger = ((LoggerLocator) getApplication()).logger();
        logger.info("TestActivity onCreate");

        final AsyncBuoyDb buoyDb = ((BuoyDbLocator) getApplication()).asyncBuoyDb();
        final BuoyTask buoyTask = ((BuoyTaskLocator) getApplication()).buoyTask();

        final Buoy buoy = Buoys.getBuoys().get(0);

        final BuoyExpression expression = new BuoyExpression(
                BuoyOperator.GREATER_THAN,
                new BuoyFunctionOperand(BuoyMetric.WAVE_HEIGHT, BuoyFunction.AVERAGE, 3, 0),
                new BuoyLiteralOperand(1.0));

        Callback<Void> callback = new Callback<Void>() {
            @Override
            public void onSuccess(Void aVoid) {
                buoyTask.start();
                logger.info("rule created!");
            }

            @Override
            public void onError(Throwable t) {
                logger.error("error occurred updating configuration", t);
            }
        };

        final Callback<Void> updateCallback = new Callback<Void>() {
            @Override
            public void onSuccess(Void aVoid) {
                logger.info("rule updated!");
            }

            @Override
            public void onError(Throwable t) {
                logger.error("unexpected error occurred updating rule", t);
            }
        };

        Callback<Long> createCallback = new Callback<Long>() {
            @Override
            public void onSuccess(Long ruleId) {
                buoyDb.updateRule(ruleId, Collections.singleton(buoy.getId()), updateCallback);
                buoyDb.updateRule(ruleId, Collections.singletonList(expression), updateCallback);
            }

            @Override
            public void onError(Throwable t) {
                logger.info("rule already exists!");
            }
        };

        buoyDb.updateConfiguration(new BuoyConfiguration(buoy.getId(), true), callback);
        buoyDb.createRule("test", createCallback);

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
