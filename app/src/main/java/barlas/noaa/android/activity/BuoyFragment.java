package barlas.noaa.android.activity;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.design.widget.FloatingActionButton;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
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
import barlas.noaa.function.CountDownCallback;
import barlas.noaa.geolocation.SortOrder;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;
import barlas.noaa.task.TaskListener;
import barlas.noaa.units.ConversionUtil;

public class BuoyFragment extends StationFragment<Buoy> {

    private static final int OBSERVATION_LOOKBACK = 5;

    private static final ColorMapping[] COLOR_MAPPINGS = {
            new ColorMapping(Integer.MIN_VALUE, 10, R.drawable.rect_lightgrey),
            new ColorMapping(10, 13, R.drawable.rect_lightblue),
            new ColorMapping(13, 15, R.drawable.rect_blue),
            new ColorMapping(15, 18, R.drawable.rect_navy),
            new ColorMapping(18, Integer.MAX_VALUE, R.drawable.rect_purple)
    };

    private static final String EXTRA_BUOY = "buoy";

    private static final String FORMAT_WAVE = "%.1f ft @ %.1f s";
    private static final String FORMAT_DISTANCE = "%d miles";

    private static final double MAX_WAVEHT = 20;

    private TaskListener listener;

    private Logger logger;
    private AsyncBuoyDb buoyDb;
    private BuoyTask buoyTask;

    private ListView listView;
    private FloatingActionButton fab;
    private List<Buoy> renderedBuoys;

    public BuoyFragment() {
        super("buoy");
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        super.onCreateView(inflater, container, savedInstanceState);

        buoyDb = ((BuoyDbLocator) getActivity().getApplication()).asyncBuoyDb();
        buoyTask = ((BuoyTaskLocator) getActivity().getApplication()).buoyTask();
        logger = ((LoggerLocator) getActivity().getApplication()).logger();
        logger.info("onCreateView this=" + this);

        renderedBuoys = new ArrayList<>();
        listener = new Listener();
        buoyTask.register(listener);

        View layout = inflater.inflate(R.layout.fragment_buoy, null);
        listView = (ListView) layout.findViewById(R.id.list);
        fab = (FloatingActionButton) layout.findViewById(R.id.fab);

        startReload();

        return layout;
    }

    @Override
    public void onDestroyView() {
        logger.info("onDestroyView, this=" + this);
        super.onDestroyView();
        buoyTask.unregister(listener);
    }

    @Override
    protected void updateConfigurations(List<Buoy> buoys, boolean add) {
        AtomicInteger countDown = new AtomicInteger(buoys.size());
        for (Buoy buoy : buoys) {
            buoyDb.updateConfiguration(
                    new BuoyConfiguration(buoy.getId(), add),
                    new BuoyConfigurationUpdateCallback(countDown, buoy.getId()));
        }
    }

    @Override
    protected void onSortChanged(SortOrder sortOrder) {
        ((ArrayAdapter)listView.getAdapter()).notifyDataSetChanged();
    }

    @Override
    protected List<Buoy> getRenderedStations() {
        return renderedBuoys;
    }

    private void startReload() {
        buoyDb.getConfigurations(true, new BuoyConfigurationCallback());
    }

    private void setListAdapterInUiThread(final List<Buoy> buoys, final Map<String, List<BuoyObservation>> observations) {
        logger.info("setListAdapterInUiThread, this=" + this);
        final Activity activity = getActivity();

        // activity may have been detached concurrently!
        if (activity != null) {
            activity.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    setListAdapter(activity, buoys, observations);
                }
            });
        }
    }

    private void setListAdapter(Activity activity, List<Buoy> buoys, Map<String, List<BuoyObservation>> observations) {
        renderedBuoys = buoys;
        fab.setOnClickListener(newStationSelectionClickListener(Buoys.getDifference(buoys), true));
        listView.setAdapter(new BuoyListAdapter(activity, buoys, observations));
        listView.setOnItemClickListener(new BuoyClickListener(buoys));
    }

    class BuoyClickListener implements AdapterView.OnItemClickListener {
        final List<Buoy> buoys;

        BuoyClickListener(List<Buoy> buoys) {
            this.buoys = buoys;
        }

        @Override
        public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
            startBuoyObservationActivity(buoys.get(position));
        }
    }

    private void startBuoyObservationActivity(Buoy buoy) {
        Intent intent = new Intent(getActivity(), BuoyActivity.class);
        intent.putExtra(EXTRA_BUOY, buoy);
        startActivity(intent);
    }

    private static List<Buoy> getBuoys(List<BuoyConfiguration> configurations) {
        List<Buoy> buoys = new ArrayList<>();

        for (BuoyConfiguration configuration : configurations) {
            buoys.add(Buoys.getBuoy(configuration.getId()));
        }

        return buoys;
    }

    class Listener implements TaskListener {
        @Override
        public void onStart() {

        }

        @Override
        public void onUpdate(@NonNull String value) {
            startReload();
        }

        @Override
        public void onComplete() {

        }

        @Override
        public void onError() {

        }
    }

    class BuoyConfigurationUpdateCallback extends CountDownCallback<Void> {
        final String buoyId;

        BuoyConfigurationUpdateCallback(AtomicInteger countDown, String buoyId) {
            super(countDown);
            this.buoyId = buoyId;
        }

        @Override
        protected void onSuccess(Void aVoid, boolean done) {
            logger.info("successfully updated enabled state for " + buoyId);
            if (done) {
                startReload();
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred updating enabled state for " + buoyId, t);
        }
    }

    class BuoyConfigurationCallback implements Callback<List<BuoyConfiguration>> {
        @Override
        public void onSuccess(List<BuoyConfiguration> configurations) {
            if (configurations.isEmpty()) {
                update(new ArrayList<Buoy>(), new HashMap<String, List<BuoyObservation>>());
                return;
            }

            AtomicInteger countDown = new AtomicInteger(configurations.size());

            List<Buoy> buoys = getBuoys(configurations);
            sort(buoys);

            Map<String, List<BuoyObservation>> observations = new ConcurrentHashMap<>();
            for (BuoyConfiguration configuration : configurations) {
                Callback<List<BuoyObservation>> callback = new BuoyObservationsCallback(configuration.getId(), countDown, buoys, observations);
                buoyDb.getObservations(configuration.getId(), OBSERVATION_LOOKBACK, callback);
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying buoy configurations", t);
        }
    }

    private void update(final List<Buoy> buoys, Map<String, List<BuoyObservation>> observations) {
        // update ui
        setListAdapterInUiThread(buoys, observations);

        // initiate reload of buoy observation data (may be no-op)
        buoyTask.start();
    }

    class BuoyObservationsCallback extends CountDownCallback<List<BuoyObservation>> {
        final String buoyId;
        final List<Buoy> buoys;
        final Map<String, List<BuoyObservation>> observations;

        BuoyObservationsCallback(String buoyId, AtomicInteger countDown, List<Buoy> buoys, Map<String, List<BuoyObservation>> observations) {
            super(countDown);
            this.buoyId = buoyId;
            this.buoys = buoys;
            this.observations = observations;
        }

        @Override
        public void onSuccess(List<BuoyObservation> list, boolean done) {
            observations.put(buoyId, list);

            if (done) {
                update(buoys, observations);
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying buoy observations", t);
        }
    }

    class BuoyListAdapter extends ArrayAdapter<Buoy> {
        final List<Buoy> buoys;
        final Map<String, List<BuoyObservation>> observations;

        private BuoyListAdapter(Context context, List<Buoy> buoys, Map<String, List<BuoyObservation>> observations) {
            super(context, R.layout.listitem_buoy, new ArrayList<>(buoys));
            this.buoys = buoys;
            this.observations = observations;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Buoy buoy = buoys.get(position);
            List<BuoyObservation> obs = observations.get(buoy.getId());

            ViewGroup container;
            if (convertView == null) {
                container = (ViewGroup) LayoutInflater.from(getContext()).inflate(R.layout.listitem_buoy, null);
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

            BuoyObservation latest = !obs.isEmpty() ? obs.get(0) : null;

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
                timeView.setText(ConversionUtil.formatTimeAsHoursAndMinutes(System.currentTimeMillis() - latest.getTime()));
            } else {
                waveHeightView.setText("");
                waveChangeView.setImageResource(0);
                waveMeterViewLayoutParams.width = 0;
                timeView.setText("");
            }

            return container;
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

}