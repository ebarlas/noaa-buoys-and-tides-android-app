package barlas.noaa.android.activity;

import android.app.TaskStackBuilder;
import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.v4.app.NavUtils;
import android.support.v7.app.AppCompatActivity;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.view.MenuItem;

import java.util.List;
import java.util.concurrent.TimeUnit;

import barlas.noaa.R;
import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.db.AsyncBuoyDb;
import barlas.noaa.buoy.db.BuoyDbLocator;
import barlas.noaa.buoy.task.BuoyTask;
import barlas.noaa.buoy.task.BuoyTaskLocator;
import barlas.noaa.function.Callback;
import barlas.noaa.geolocation.GeoLocation;
import barlas.noaa.gps.LocationService;
import barlas.noaa.gps.LocationServiceLocator;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;
import barlas.noaa.task.TaskListener;

public class BuoyActivity extends AppCompatActivity {

    /**
     * Examine last 24 observations
     */
    private static final int BUOY_METRIC_LOOKBACK = 24;

    /**
     * Only query observations within last day
     */
    private static final long OBSERVATION_LOOK_BACK_TIME = TimeUnit.DAYS.toMillis(1);

    private static final String EXTRA_BUOY = "buoy";

    private static final String TASK_CLIENT = "BuoyActivity";

    private static final String TITLE = "Buoy Station";

    private AsyncBuoyDb buoyDb;
    private BuoyTask buoyTask;
    private Logger logger;

    private Buoy buoy;
    private TaskListener listener;

    private BuoyRecyclerViewAdapter recyclerViewAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        buoy = (Buoy) getIntent().getSerializableExtra(EXTRA_BUOY);

        LocationService locationService = ((LocationServiceLocator) getApplication()).locationService();
        Location loc = locationService.getLastBestLocation();
        GeoLocation location = loc == null ? null : new GeoLocation(loc.getLatitude(), loc.getLongitude());

        setContentView(R.layout.activity_buoy);

        recyclerViewAdapter = new BuoyRecyclerViewAdapter(this, location, buoy);

        RecyclerView recyclerView = (RecyclerView) findViewById(R.id.recycler_view);
        recyclerView.setHasFixedSize(true);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(recyclerViewAdapter);

        buoyDb = ((BuoyDbLocator) getApplication()).asyncBuoyDb();
        buoyTask = ((BuoyTaskLocator) getApplication()).buoyTask();
        logger = ((LoggerLocator) getApplication()).logger();

        listener = new BuoyTaskListener();

        buoyTask.register(listener);

        getSupportActionBar().setDisplayShowTitleEnabled(true);
        getSupportActionBar().setDisplayShowHomeEnabled(true);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle(TITLE);

        long lookBackTime = System.currentTimeMillis() - OBSERVATION_LOOK_BACK_TIME;
        buoyDb.getObservations(buoy.getId(), lookBackTime, BUOY_METRIC_LOOKBACK, new BuoyObservationsCallback(true));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        buoyTask.unregister(listener);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            Intent upIntent = NavUtils.getParentActivityIntent(this);
            if (NavUtils.shouldUpRecreateTask(this, upIntent)) {
                // This activity is NOT part of this app's task, so create a new task
                // when navigating up, with a synthesized back stack.
                TaskStackBuilder.create(this)
                        // Add all of this activity's parents to the back stack
                        .addNextIntentWithParentStack(upIntent)
                        // Navigate up to the closest parent
                        .startActivities();
            } else {
                // This activity is part of this app's task, so simply
                // navigate up to the logical parent activity.
                NavUtils.navigateUpTo(this, upIntent);
            }
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    class BuoyObservationsCallback implements Callback<List<BuoyObservation>> {
        final boolean startTask;

        BuoyObservationsCallback(boolean startTask) {
            this.startTask = startTask;
        }

        @Override
        public void onSuccess(final List<BuoyObservation> observations) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    recyclerViewAdapter.updateObservations(observations);
                }
            });

            if (startTask) {
                buoyTask.start(TASK_CLIENT);
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying buoy observations", t);
        }
    }

    class BuoyTaskListener implements TaskListener {
        @Override
        public void onStart() {}

        @Override
        public void onUpdate(@NonNull String buoyId) {
            if (buoy.getId().equals(buoyId)) {
                long lookBackTime = System.currentTimeMillis() - OBSERVATION_LOOK_BACK_TIME;
                buoyDb.getObservations(buoy.getId(), lookBackTime, BUOY_METRIC_LOOKBACK, new BuoyObservationsCallback(false));
            }
        }

        @Override
        public void onComplete() {}

        @Override
        public void onError() {}
    }

}
