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
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import barlas.noaa.R;
import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyConfiguration;
import barlas.noaa.buoy.BuoyMetric;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.Buoys;
import barlas.noaa.buoy.db.AsyncBuoyDb;
import barlas.noaa.buoy.db.BuoyDbLocator;
import barlas.noaa.buoy.task.BuoyTask;
import barlas.noaa.buoy.task.BuoyTaskLocator;
import barlas.noaa.function.Callback;
import barlas.noaa.function.Consumer;
import barlas.noaa.function.CountDownCallback;
import barlas.noaa.geolocation.GeoLocation;
import barlas.noaa.gps.LocationService;
import barlas.noaa.gps.LocationServiceLocator;
import barlas.noaa.task.TaskListener;
import barlas.noaa.units.ConversionUtil;

public class BuoyListActivity extends DrawerMainActivity {

    /**
     * Examine last 5 observations
     */
    private static final int OBSERVATION_LOOK_BACK_COUNT = 5;

    /**
     * Only query observations within last day
     */
    private static final long OBSERVATION_LOOK_BACK_TIME = TimeUnit.DAYS.toMillis(1);

    /**
     * Discrete dominant period ranges
     */
    private static final ColorMapping[] COLOR_MAPPINGS = {
            new ColorMapping(Integer.MIN_VALUE, 10, R.drawable.rect_lightgrey),
            new ColorMapping(10, 13, R.drawable.rect_lightblue),
            new ColorMapping(13, 15, R.drawable.rect_blue),
            new ColorMapping(15, 18, R.drawable.rect_navy),
            new ColorMapping(18, Integer.MAX_VALUE, R.drawable.rect_purple)
    };

    private static final String SORT_TYPE = "buoy";

    private static final String EXTRA_BUOY = "buoy";

    private static final String TASK_CLIENT = "BuoyListActivity";

    private static final String EMPTY_TEXT = "No buoys selected.";

    private static final String FORMAT_WAVE = "%.1f ft @ %.1f s";
    private static final String FORMAT_DISTANCE = "%,d miles away";
    private static final String FORMAT_TIME = "%s ago";

    private static final double MAX_WAVEHT = 20;

    private final BuoyTaskListener taskListener = new BuoyTaskListener();

    private AsyncBuoyDb buoyDb;
    private BuoyTask buoyTask;

    private TextView emptyView;
    private ListView listView;
    private BuoyListAdapter listAdapter;
    private ProgressBar progressBar;

    private SortController<Buoy> sortController;
    private StationSelector<Buoy> stationSelector;
    private GeoLocation location;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_buoy_list);
        init(Type.BUOY);

        buoyDb = ((BuoyDbLocator) getApplication()).asyncBuoyDb();
        buoyTask = ((BuoyTaskLocator) getApplication()).buoyTask();

        listAdapter = new BuoyListAdapter();

        listView = (ListView) findViewById(R.id.list);
        listView.setAdapter(listAdapter);
        listView.setOnItemClickListener(new BuoyClickListener());
        FloatingActionButton fab = (FloatingActionButton) findViewById(R.id.fab);
        fab.setOnClickListener(new AddClickListener());

        emptyView = (TextView) findViewById(R.id.txt_empty);

        progressBar = (ProgressBar) findViewById(R.id.progress_loading);

        LocationService locationService = ((LocationServiceLocator) getApplication()).locationService();
        location = locationService.getLastBestGeoLocation();

        sortController = new SortController<>(this, SORT_TYPE, location);
        stationSelector = new StationSelector<>(new OnAddRemoveBuoy(true), new OnAddRemoveBuoy(false));

        buoyTask.register(taskListener);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        buoyTask.unregister(taskListener);
    }

    @Override
    public void onResume() {
        super.onResume();
        startReload();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.remove) {
            stationSelector.launchActivity(this, listAdapter.buoys, false);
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

    private class OnSortChange implements Runnable {
        @Override
        public void run() {
            sortController.sort(listAdapter.buoys);
            listAdapter.notifyDataSetChanged();
        }
    }

    private class OnAddRemoveBuoy implements Consumer<List<Buoy>> {
        final boolean add;

        OnAddRemoveBuoy(boolean add) {
            this.add = add;
        }

        @Override
        public void accept(List<Buoy> list) {
            ConfigurationUpdateCallback callback = new ConfigurationUpdateCallback(list.size());
            for (Buoy buoy : list) {
                buoyDb.updateConfiguration(new BuoyConfiguration(buoy.getId(), add), callback);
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
            logger.error("error occurred updating buoy configuration", t);
        }
    }

    private void startReload() {
        // start all reloads with progress spinner
        setProgressVisibilityInUiThread(true);

        // load latest buoy configurations from db
        buoyDb.getConfigurations(true, new BuoyConfigurationCallback());
    }

    class BuoyConfigurationCallback implements Callback<List<BuoyConfiguration>> {
        @Override
        public void onSuccess(final List<BuoyConfiguration> configurations) {
            final List<Buoy> buoys = Buoys.getBuoys(configurations);

            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    // sort buoys according to preference
                    sortController.sort(buoys);

                    // update model
                    listAdapter.buoys.clear();
                    listAdapter.buoys.addAll(buoys);
                    listAdapter.notifyDataSetChanged();
                    emptyView.setText("");

                    // loading process has ended, stop progress spinner
                    if (configurations.isEmpty()) {
                        setProgressVisibility(false);
                        emptyView.setText(EMPTY_TEXT);
                    }
                }
            });

            // query observations after look back timestamp
            long lookBackTime = System.currentTimeMillis() - OBSERVATION_LOOK_BACK_TIME;

            AtomicInteger countDown = new AtomicInteger(configurations.size());
            for (BuoyConfiguration configuration : configurations) {
                BuoyObservationCountDownCallback callback = new BuoyObservationCountDownCallback(countDown, configuration.getId());
                buoyDb.getObservations(configuration.getId(), lookBackTime, OBSERVATION_LOOK_BACK_COUNT, callback);
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying buoy configurations", t);
        }
    }

    class BuoyObservationCountDownCallback extends CountDownCallback<List<BuoyObservation>> {
        final String buoyId;

        BuoyObservationCountDownCallback(AtomicInteger countDown, String buoyId) {
            super(countDown);
            this.buoyId = buoyId;
        }

        @Override
        public void onSuccess(List<BuoyObservation> obs, boolean done) {
            updateObservationsInUiThread(buoyId, obs);

            if (done) {
                buoyTask.start(TASK_CLIENT);
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying buoy observations", t);
        }
    }

    private void updateItemAtPosition(String buoyId) {
        Buoy buoy = Buoys.getBuoy(buoyId);

        int index = listAdapter.buoys.indexOf(buoy);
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

    class BuoyObservationCallback implements Callback<List<BuoyObservation>> {
        final String buoyId;

        BuoyObservationCallback(String buoyId) {
            this.buoyId = buoyId;
        }

        @Override
        public void onSuccess(List<BuoyObservation> obs) {
            updateObservationsInUiThread(buoyId, obs);
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying buoy observations", t);
        }
    }

    private void updateObservationsInUiThread(final String buoyId, final List<BuoyObservation> obs) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                List<BuoyObservation> prev = listAdapter.observations.put(buoyId, obs);
                if (requiresRefresh(prev, obs)) {
                    updateItemAtPosition(buoyId);
                }
            }
        });
    }

    static boolean requiresRefresh(List<BuoyObservation> prev, List<BuoyObservation> next) {
        return prev == null || prev.isEmpty() || next.isEmpty() || prev.get(0).getTime() != next.get(0).getTime();
    }

    class BuoyClickListener implements AdapterView.OnItemClickListener {
        @Override
        public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
            startBuoyObservationActivity(listAdapter.buoys.get(position));
        }
    }

    private void startBuoyObservationActivity(Buoy buoy) {
        Intent intent = new Intent(this, BuoyActivity.class);
        intent.putExtra(EXTRA_BUOY, buoy);
        startActivity(intent);
    }

    class AddClickListener implements View.OnClickListener {
        @Override
        public void onClick(View v) {
            List<Buoy> difference = Buoys.getDifference(listAdapter.buoys);
            sortController.sort(difference);
            stationSelector.launchActivity(BuoyListActivity.this, difference, true);
        }
    }

    class BuoyTaskListener implements TaskListener {
        @Override
        public void onStart() {
            setProgressVisibilityInUiThread(true);
        }

        @Override
        public void onUpdate(@NonNull String buoyId) {
            long lookBackTime = System.currentTimeMillis() - OBSERVATION_LOOK_BACK_TIME;
            buoyDb.getObservations(buoyId, lookBackTime, OBSERVATION_LOOK_BACK_COUNT, new BuoyObservationCallback(buoyId));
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

    private static ColorMapping findColorMapping(double value) {
        for (ColorMapping colorMapping : COLOR_MAPPINGS) {
            if (value >= colorMapping.min && value < colorMapping.max) {
                return colorMapping;
            }
        }

        return COLOR_MAPPINGS[0];
    }

    static class ColorMapping {
        final double min; // inclusive
        final double max; // exclusive
        final int rect;

        ColorMapping(double min, double max, int rect) {
            this.min = min;
            this.max = max;
            this.rect = rect;
        }
    }

    class BuoyListAdapter extends BaseAdapter {
        /**
         * All {@link Buoy} instances that back the activity.
         */
        final List<Buoy> buoys = new ArrayList<>();

        /**
         * All {@link BuoyObservation} instances that back the activity.
         */
        final Map<String, List<BuoyObservation>> observations = new HashMap<>();

        @Override
        public int getCount() {
            return buoys.size();
        }

        @Override
        public Object getItem(int position) {
            return buoys.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Buoy buoy = buoys.get(position);
            List<BuoyObservation> obs = observations.get(buoy.getId());
            BuoyObservation latest = obs != null && !obs.isEmpty() ? obs.get(0) : null;

            ViewGroup container;
            if (convertView == null) {
                container = (ViewGroup) LayoutInflater.from(BuoyListActivity.this).inflate(R.layout.listitem_buoy, null);
            } else {
                container = (ViewGroup) convertView;
            }

            TextView nameView = (TextView) container.findViewById(R.id.txt_station_name);
            TextView waveHeightView = (TextView) container.findViewById(R.id.txt_wave_height);
            TextView distanceView = (TextView) container.findViewById(R.id.txt_station_distance);
            TextView timeView = (TextView) container.findViewById(R.id.observationtime);
            ImageView waveChangeView = (ImageView) container.findViewById(R.id.img_wave_height);
            ImageView waveMeterView = (ImageView) container.findViewById(R.id.wavemeter);

            nameView.setText(buoy.getName());
            distanceView.setText(location == null ? "" : String.format(FORMAT_DISTANCE, (int) Math.round(location.distanceTo(buoy))));

            // 4dp (x2) list padding + 8dp (x2) list item padding
            int margin = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 24, getResources().getDisplayMetrics());
            int maxWidth = parent.getWidth() - margin;
            ViewGroup.LayoutParams waveMeterViewLayoutParams = waveMeterView.getLayoutParams();

            if (latest != null && latest.getWaveHeight() != null && latest.getDominantPeriod() != null) {
                int consecWave = BuoyMetric.WAVE_HEIGHT.countConsecutive(obs);
                double heightPercent = Math.min(MAX_WAVEHT, latest.getWaveHeight()) / MAX_WAVEHT;
                waveMeterViewLayoutParams.width = (int) Math.round(heightPercent * maxWidth);
                ColorMapping colorMapping = findColorMapping(latest.getDominantPeriod());
                waveMeterView.setBackgroundResource(colorMapping.rect);
                waveHeightView.setText(String.format(FORMAT_WAVE, latest.getWaveHeight(), latest.getDominantPeriod()));
                waveChangeView.setImageResource(consecWave == 0 ? 0 : (consecWave > 0 ? R.drawable.ic_arrowup : R.drawable.ic_arrowdown));
                String timeText = String.format(FORMAT_TIME, ConversionUtil.formatTimeAsHoursAndMinutes(System.currentTimeMillis() - latest.getTime()));
                timeView.setText(timeText);

                ScaleAnimation animation = new ScaleAnimation(0, 1, 1, 1, Animation.RELATIVE_TO_SELF, 0, Animation.RELATIVE_TO_SELF, 0);
                animation.setDuration(1000);
                waveMeterView.startAnimation(animation);
            } else {
                waveHeightView.setText("");
                waveChangeView.setImageResource(0);
                waveMeterViewLayoutParams.width = 0;
                timeView.setText("");
            }

            return container;
        }

    }

}
