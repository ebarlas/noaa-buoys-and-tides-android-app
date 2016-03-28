package barlas.noaa.android.activity;

import android.app.TaskStackBuilder;
import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.support.v4.app.NavUtils;
import android.support.v7.app.AppCompatActivity;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.view.MenuItem;

import java.util.List;
import java.util.concurrent.TimeUnit;

import barlas.noaa.R;
import barlas.noaa.function.AbstractCallback;
import barlas.noaa.geolocation.GeoLocation;
import barlas.noaa.gps.LocationService;
import barlas.noaa.gps.LocationServiceLocator;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;
import barlas.noaa.tide.Tide;
import barlas.noaa.tide.TideStation;
import barlas.noaa.tide.db.AsyncTideDb;
import barlas.noaa.tide.db.TideDbLocator;

public class TideActivity extends AppCompatActivity {

    private static final int TIDE_RANGE = 2;
    private static final long INTERPOLATION_INTERVAL = TimeUnit.MINUTES.toMillis(15);

    private static final String EXTRA_TIDE = "tide";
    private static final String EXTRA_TYPE = "type";

    private static final String TYPE_TIDE = "TIDE";
    private static final String TITLE = "Tide Station";

    private GeoLocation location;
    private TideStation tideStation;

    private RecyclerView recyclerView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        tideStation = (TideStation) getIntent().getSerializableExtra(EXTRA_TIDE);

        LocationService locationService = ((LocationServiceLocator) getApplication()).locationService();
        Location loc = locationService.getLastBestLocation();
        location = loc == null ? null : new GeoLocation(loc.getLatitude(), loc.getLongitude());

        setContentView(R.layout.activity_tide);

        recyclerView = (RecyclerView) findViewById(R.id.recycler_view);
        recyclerView.setHasFixedSize(true);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(new TideRecyclerViewAdapter(this, location, tideStation, null, null));

        AsyncTideDb tideDb = ((TideDbLocator) getApplication()).asyncTideDb();

        final Logger logger = ((LoggerLocator) getApplication()).logger();

        getSupportActionBar().setDisplayShowTitleEnabled(true);
        getSupportActionBar().setDisplayShowHomeEnabled(true);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle(TITLE);

        long now = System.currentTimeMillis();

        // get previous 2, next 2 tides
        tideDb.getTides(tideStation.getId(), now, TIDE_RANGE, new AbstractCallback<List<Tide>>(logger) {
            @Override
            public void onSuccess(List<Tide> tides) {
                onTides(tides);
            }
        });
    }

    private void onTides(List<Tide> tides) {
        // only proceed if all tides were returned
        if (tides.size() == TIDE_RANGE * 2) {
            updateRecyclerView(TideNow.newInstance(tides), Tide.interpolate(tides, INTERPOLATION_INTERVAL));
        }
    }

    private void updateRecyclerView(final TideNow tideNow, final List<Tide> interpolation) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                recyclerView.setAdapter(new TideRecyclerViewAdapter(TideActivity.this, location, tideStation, tideNow, interpolation));
            }
        });
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            Intent upIntent = NavUtils.getParentActivityIntent(this);
            upIntent.putExtra(EXTRA_TYPE, TYPE_TIDE);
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

}
