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

import java.util.ArrayList;
import java.util.List;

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
import barlas.noaa.task.TaskListener;

public class BuoyActivity extends AppCompatActivity {

    private static final int BUOY_METRIC_LOOKBACK = 24;

    private static final String EXTRA_BUOY = "buoy";
    private static final String EXTRA_TYPE = "type";

    private String type;

    private AsyncBuoyDb buoyDb;
    private BuoyTask buoyTask;

    private GeoLocation location;
    private Buoy buoy;
    private TaskListener listener;

    private RecyclerView recyclerView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        buoy = (Buoy) getIntent().getSerializableExtra(EXTRA_BUOY);
        type = getIntent().getStringExtra(EXTRA_TYPE);

        LocationService locationService = ((LocationServiceLocator) getApplication()).locationService();
        Location loc = locationService.getLastBestLocation();
        location = loc == null ? null : new GeoLocation(loc.getLatitude(), loc.getLongitude());

        setContentView(R.layout.activity_buoy);

        recyclerView = (RecyclerView) findViewById(R.id.recycler_view);
        recyclerView.setHasFixedSize(true);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(new BuoyRecyclerViewAdapter(this, location, buoy, new ArrayList<BuoyObservation>()));

        buoyDb = ((BuoyDbLocator) getApplication()).asyncBuoyDb();
        buoyTask = ((BuoyTaskLocator) getApplication()).buoyTask();

        listener = new Listener();

        buoyTask.register(listener);

        getSupportActionBar().setDisplayShowTitleEnabled(true);
        getSupportActionBar().setDisplayShowHomeEnabled(true);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle("Buoy Activity");

        startReload();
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
            if (type != null) {
                upIntent.putExtra(EXTRA_TYPE, type);
            }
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

    private void startReload() {
        buoyDb.getObservations(buoy.getId(), BUOY_METRIC_LOOKBACK, new BuoyObservationsCallback());
    }

    class BuoyObservationsCallback implements Callback<List<BuoyObservation>> {
        @Override
        public void onSuccess(final List<BuoyObservation> observations) {
            if (observations.isEmpty()) {
                return;
            }

            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    recyclerView.setAdapter(new BuoyRecyclerViewAdapter(BuoyActivity.this, location, buoy, observations));
                }
            });

            buoyTask.start();
        }

        @Override
        public void onError(Throwable t) {

        }
    }

    class Listener implements TaskListener {
        @Override
        public void onStart() {

        }

        @Override
        public void onUpdate(@NonNull String buoyId) {
            if (BuoyActivity.this.buoy.getId().equals(buoyId)) {
                startReload();
            }
        }

        @Override
        public void onComplete() {

        }

        @Override
        public void onError() {

        }
    }

}
