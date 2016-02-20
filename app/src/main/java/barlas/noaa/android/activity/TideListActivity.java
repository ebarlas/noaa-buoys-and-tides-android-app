package barlas.noaa.android.activity;

import android.content.Intent;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.design.widget.FloatingActionButton;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.ScaleAnimation;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import barlas.noaa.R;
import barlas.noaa.function.Callback;
import barlas.noaa.function.Consumer;
import barlas.noaa.function.CountDownCallback;
import barlas.noaa.geolocation.GeoLocation;
import barlas.noaa.gps.LocationService;
import barlas.noaa.gps.LocationServiceLocator;
import barlas.noaa.logger.LoggerLocator;
import barlas.noaa.task.TaskListener;
import barlas.noaa.tide.Tide;
import barlas.noaa.tide.TideInterpolation;
import barlas.noaa.tide.TideStation;
import barlas.noaa.tide.TideStations;
import barlas.noaa.tide.db.AsyncTideDb;
import barlas.noaa.tide.db.TideConfiguration;
import barlas.noaa.tide.db.TideDbLocator;
import barlas.noaa.tide.task.TideTask;
import barlas.noaa.tide.task.TideTaskLocator;

public class TideListActivity extends DrawerMainActivity {

    private static final String EXTRA_TIDE = "tide";

    private static final String FORMAT_TIDE = "%1$.2f ft @ %2$tl:%2$tM %2$Tp";
    private static final String FORMAT_LEVEL = "%.2f ft";
    private static final String FORMAT_DISTANCE = "%d miles";

    private final List<TideStation> tideStations = new ArrayList<>();
    private final Map<String, List<Tide>> tides = new HashMap<>();
    private final TideTaskListener tideTaskListener = new TideTaskListener();

    private AsyncTideDb tideDb;
    private TideTask tideTask;

    private ListView listView;
    private TideListAdapter listAdapter;
    private ProgressBar progressBar;

    private SortController<TideStation> sortController;
    private StationSelector<TideStation> stationSelector;
    private GeoLocation location;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tide_list);
        init(Type.TIDE);

        tideDb = ((TideDbLocator) getApplication()).asyncTideDb();
        tideTask = ((TideTaskLocator) getApplication()).tideTask();
        logger = ((LoggerLocator) getApplication()).logger();

        listAdapter = new TideListAdapter();

        tideTask.register(tideTaskListener);

        listView = (ListView) findViewById(R.id.list);
        listView.setAdapter(listAdapter);
        listView.setOnItemClickListener(new StationClickListener());
        FloatingActionButton fab = (FloatingActionButton) findViewById(R.id.fab);
        fab.setOnClickListener(new AddClickListener());

        progressBar = (ProgressBar) findViewById(R.id.progress_loading);

        LocationService locationService = ((LocationServiceLocator) getApplication()).locationService();
        location = locationService.getLastBestGeoLocation();

        sortController = new SortController<>(this, "tide", location);
        stationSelector = new StationSelector<>(new OnAddRemoveStation(true), new OnAddRemoveStation(false));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        tideTask.unregister(tideTaskListener);
    }

    @Override
    public void onResume() {
        super.onResume();
        startReload();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.remove) {
            stationSelector.launchActivity(this, tideStations, false);
            return true;
        }

        if (item.getItemId() == R.id.sort) {
            sortController.showSortDialog(new OnSortChange());
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        stationSelector.onActivityResult(requestCode, resultCode, data);
    }

    private void setProgressVisibilityInUiThread(final boolean visible) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                setProgressVisibility(visible);
            }
        });
    }

    private void setProgressVisibility(boolean visible) {
        progressBar.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
    }

    private class AddClickListener implements View.OnClickListener {
        @Override
        public void onClick(View v) {
            List<TideStation> difference = TideStations.getDifference(tideStations);
            sortController.sort(difference);
            stationSelector.launchActivity(TideListActivity.this, difference, true);
        }
    }

    class StationClickListener implements AdapterView.OnItemClickListener {
        @Override
        public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
            startTideActivity(tideStations.get(position));
        }
    }

    private void startTideActivity(TideStation station) {
        Intent intent = new Intent(this, TideActivity.class);
        intent.putExtra(EXTRA_TIDE, station);
        startActivity(intent);
    }

    class OnSortChange implements Runnable {
        @Override
        public void run() {
            sortController.sort(tideStations);
            listAdapter.notifyDataSetChanged();
        }
    }

    class OnAddRemoveStation implements Consumer<List<TideStation>> {
        final boolean add;

        OnAddRemoveStation(boolean add) {
            this.add = add;
        }

        @Override
        public void accept(List<TideStation> list) {
            ConfigurationUpdateCallback callback = new ConfigurationUpdateCallback(list.size());
            for (TideStation station : list) {
                tideDb.updateConfiguration(station.getId(), add, callback);
            }
        }
    }

    class ConfigurationUpdateCallback extends CountDownCallback<Void> {
        ConfigurationUpdateCallback(int count) {
            super(count);
        }

        @Override
        protected void onSuccess(Void v, boolean done) {
            if(done) {
                startReload();
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred updating tide configuration", t);
        }
    }

    private void startReload() {
        // start all reloads with progress spinner
        setProgressVisibilityInUiThread(true);

        // load latest configurations from db
        tideDb.getConfigurations(true, new TideConfigurationCallback());
    }

    class TideConfigurationCallback implements Callback<List<TideConfiguration>> {
        @Override
        public void onSuccess(final List<TideConfiguration> configurations) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    tideStations.clear();
                    tideStations.addAll(getStations(configurations));
                    sortController.sort(tideStations);
                    listAdapter.notifyDataSetChanged();

                    // loading process has ended, stop progress spinner
                    if (configurations.isEmpty()) {
                        setProgressVisibility(false);
                    }
                }
            });

            long now = System.currentTimeMillis();
            AtomicInteger countDown = new AtomicInteger(configurations.size());
            for (TideConfiguration configuration : configurations) {
                TidesCountDownCallback callback = new TidesCountDownCallback(countDown, configuration.getId());
                tideDb.getTides(configuration.getId(), now, callback);
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying tide configurations", t);
        }
    }

    class TidesCountDownCallback extends CountDownCallback<List<Tide>> {
        final String stationId;

        TidesCountDownCallback(AtomicInteger countDown, String stationId) {
            super(countDown);
            this.stationId = stationId;
        }

        @Override
        public void onSuccess(List<Tide> list, boolean done) {
            updateTidesInUiThread(stationId, list);

            if (done) {
                tideTask.start("TideListActivity");
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying tide levels", t);
        }
    }

    class TidesCallback implements Callback<List<Tide>> {
        final String stationId;

        TidesCallback(String stationId) {
            this.stationId = stationId;
        }

        @Override
        public void onSuccess(List<Tide> list) {
            updateTidesInUiThread(stationId, list);
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying tide levels", t);
        }
    }

    private void updateTidesInUiThread(final String stationId, final List<Tide> list) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                List<Tide> prev = tides.put(stationId, list);
                if (requiresRefresh(prev, list)) {
                    updateItemAtPosition(stationId);
                }
            }
        });
    }

    private void updateItemAtPosition(String stationId) {
        TideStation station = TideStations.getTideStation(stationId);

        int index = tideStations.indexOf(station);
        if (index < 0) {
            return;
        }

        updateItemAtPosition(index);
    }

    /**
     * http://stackoverflow.com/questions/2123083/android-listview-refresh-single-row
     */
    private void updateItemAtPosition(int position) {
        int visiblePosition = listView.getFirstVisiblePosition();
        View view = listView.getChildAt(position - visiblePosition);
        listAdapter.getView(position, view, listView);
    }

    boolean requiresRefresh(List<Tide> prev, List<Tide> next) {
        return prev == null || prev.isEmpty() || next.isEmpty() || prev.get(0).getTime() != next.get(0).getTime();
    }

    private static List<TideStation> getStations(List<TideConfiguration> configurations) {
        List<TideStation> filtered = new ArrayList<>();
        for (TideConfiguration configuration : configurations) {
            filtered.add(TideStations.getTideStation(configuration.getId()));
        }
        return filtered;
    }

    class TideTaskListener implements TaskListener {
        @Override
        public void onStart() {
            setProgressVisibilityInUiThread(true);
        }

        @Override
        public void onUpdate(@NonNull String stationId) {
            tideDb.getTides(stationId, System.currentTimeMillis(), new TidesCallback(stationId));
        }

        @Override
        public void onComplete() {
            setProgressVisibilityInUiThread(false);
        }

        @Override
        public void onError() {
            setProgressVisibilityInUiThread(false);
        }
    }

    private class TideListAdapter extends ArrayAdapter<TideStation> {
        TideListAdapter() {
            super(TideListActivity.this, R.layout.listitem_tide, tideStations);
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            TideStation station = tideStations.get(position);
            List<Tide> list = tides.get(station.getId());

            Tide previous = null;
            Tide next = null;
            if (list != null && !list.isEmpty()) {
                previous = list.get(0);
                next = list.get(1);
            }

            ViewGroup container;
            if (convertView == null) {
                container = (ViewGroup) LayoutInflater.from(getContext()).inflate(R.layout.listitem_tide, null);
            } else {
                container = (ViewGroup) convertView;
            }

            TextView nameView = (TextView) container.findViewById(R.id.txt_station_name);
            TextView levelView = (TextView) container.findViewById(R.id.txt_tide_level);
            TextView changeView = (TextView) container.findViewById(R.id.txt_tide_change);
            TextView distanceView = (TextView) container.findViewById(R.id.txt_station_distance);
            ImageView tideChangeImageView = (ImageView) container.findViewById(R.id.img_tide_change);
            ImageView tideMeterView = (ImageView) container.findViewById(R.id.img_tide_meter);

            nameView.setText(station.getName());
            distanceView.setText(location == null ? "" : String.format(FORMAT_DISTANCE, (int) Math.round(location.distanceTo(station))));

            if (previous == null || next == null) {
                levelView.setText("");
                tideChangeImageView.setImageResource(0);
                changeView.setText("");
                tideMeterView.getLayoutParams().width = 0;
                return container;
            }

            double range = next.getLevel() - previous.getLevel();
            double levelPercent = TideInterpolation.level(previous.getTime(), next.getTime(), System.currentTimeMillis());
            double level = previous.getLevel() + range * levelPercent;

            // 4dp (x2) list padding + 8dp (x2) list item padding
            int margin = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 24, getResources().getDisplayMetrics());
            int maxWidth = parent.getWidth() - margin;
            ViewGroup.LayoutParams tideMeterViewLayoutParams = tideMeterView.getLayoutParams();

            tideChangeImageView.setImageResource(next.getLevel() > previous.getLevel() ? R.drawable.ic_arrowup : R.drawable.ic_arrowdown);
            changeView.setText(String.format(FORMAT_TIDE, next.getLevel(), new Date(next.getTime())));
            levelView.setText(String.format(FORMAT_LEVEL, level));
            tideMeterViewLayoutParams.width = (int) Math.round((next.isHigh() ? levelPercent : 1 - levelPercent) * maxWidth);

            ScaleAnimation animation = new ScaleAnimation(0, 1, 1, 1, Animation.RELATIVE_TO_SELF, 0, Animation.RELATIVE_TO_SELF, 0);
            animation.setDuration(1000);
            tideMeterView.startAnimation(animation);

            return container;
        }

    }

}
