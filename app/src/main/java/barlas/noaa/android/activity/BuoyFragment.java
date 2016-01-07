package barlas.noaa.android.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.support.v4.app.Fragment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import barlas.noaa.R;
import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyConfiguration;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.Buoys;
import barlas.noaa.buoy.db.AsyncBuoyDb;
import barlas.noaa.buoy.db.BuoyDbLocator;
import barlas.noaa.buoy.task.BuoyTask;
import barlas.noaa.buoy.task.BuoyTaskLocator;
import barlas.noaa.function.Callback;
import barlas.noaa.function.CountDownCallback;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;
import barlas.noaa.units.ConversionUtil;

public class BuoyFragment extends Fragment {

    private static final int REQUEST_ADD = 17;
    private static final int REQUEST_REMOVE = 18;

    private static final ColorMapping[] COLOR_MAPPINGS = {
            new ColorMapping(Integer.MIN_VALUE, 10, R.drawable.rect_lightgrey),
            new ColorMapping(10, 13, R.drawable.rect_lightblue),
            new ColorMapping(13, 15, R.drawable.rect_blue),
            new ColorMapping(15, 18, R.drawable.rect_navy),
            new ColorMapping(18, Integer.MAX_VALUE, R.drawable.rect_purple)
    };

    private static final String EXTRA_BUOY = "buoy";
    private static final String EXTRA_STATIONS = "stations";

    private static final String FORMAT_WAVE = "%.1f ft @ %.1f s";
    private static final String FORMAT_WIND = "%.1f kt @ %d° %s";

    private static final double MAX_WAVEHT = 20;

    private Observer observer;

    private AsyncBuoyDb buoyDb;
    private Logger logger;
    private BuoyTask buoyTask;

    private ListView listView;
    private ImageView addImageView;
    private ImageView removeImageView;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        buoyDb = ((BuoyDbLocator) getActivity().getApplication()).asyncBuoyDb();
        logger = ((LoggerLocator) getActivity().getApplication()).logger();
        buoyTask = ((BuoyTaskLocator) getActivity().getApplication()).buoyTask();

        observer = new Observer();
        buoyTask.register(observer);

        View layout = inflater.inflate(R.layout.fragment_buoy, null);
        listView = (ListView) layout.findViewById(R.id.list);
        addImageView = (ImageView) layout.findViewById(R.id.add);
        removeImageView = (ImageView) layout.findViewById(R.id.remove);

        startReload();

        return layout;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        buoyTask.unregister(observer);
    }

    private void startReload() {
        buoyDb.getConfigurations(true, new BuoyConfigurationCallback());
    }

    void setListAdapterInUiThread(final List<Buoy> buoys, final Map<String, List<BuoyObservation>> observations) {
        getActivity().runOnUiThread(new Runnable() {
            @Override
            public void run() {
                listView.setAdapter(new BuoyListAdapter(buoys, observations));
                listView.setOnItemClickListener(new BuoyClickListener(buoys));
            }
        });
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

    private void startBuoySelectionActivity(List<Buoy> buoys, boolean add) {
        if (buoys.isEmpty()) {
            Toast.makeText(getActivity(), "All buoys are already " + (add ? "enabled" : "disabled") + "!", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(getActivity(), StationSelectionActivity.class);
        intent.putExtra(EXTRA_STATIONS, (Serializable) buoys);
        startActivityForResult(intent, add ? REQUEST_ADD : REQUEST_REMOVE);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_ADD || requestCode == REQUEST_REMOVE) {
            if (resultCode == Activity.RESULT_OK) {
                List<Buoy> buoys = (List<Buoy>) data.getSerializableExtra(EXTRA_STATIONS);
                AtomicInteger countDown = new AtomicInteger(buoys.size());
                for (Buoy buoy : buoys) {
                    buoyDb.updateConfiguration(
                            new BuoyConfiguration(buoy.getId(), requestCode == REQUEST_ADD),
                            new BuoyConfigurationUpdateCallback(countDown, buoy.getId()));
                }
            }
        }
    }

    private static List<Buoy> getDisabledBuoys(List<Buoy> enabled) {
        List<Buoy> disabled = Buoys.getBuoys();

        Iterator<Buoy> it = disabled.iterator();
        while (it.hasNext()) {
            if (enabled.contains(it.next())) {
                it.remove();
            }
        }

        return disabled;
    }

    private static List<Buoy> getBuoys(List<BuoyConfiguration> configurations) {
        List<Buoy> buoys = Buoys.getBuoys();

        Iterator<Buoy> it = buoys.iterator();
        while (it.hasNext()) {
            if (!contains(configurations, it.next().getId())) {
                it.remove();
            }
        }

        return buoys;
    }

    private static boolean contains(List<BuoyConfiguration> configurations, String buoyId) {
        for (BuoyConfiguration configuration : configurations) {
            if (configuration.getId().equals(buoyId)) {
                return true;
            }
        }

        return false;
    }

    class AddRemoveButtonClickListener implements View.OnClickListener {
        final List<Buoy> buoys;
        final boolean add;

        public AddRemoveButtonClickListener(List<Buoy> buoys, boolean add) {
            this.buoys = buoys;
            this.add = add;
        }

        @Override
        public void onClick(View v) {
            startBuoySelectionActivity(buoys, add);
        }
    }

    class Observer implements Runnable {
        @Override
        public void run() {
            startReload();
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

            Map<String, List<BuoyObservation>> observations = new ConcurrentHashMap<>();
            for (BuoyConfiguration configuration : configurations) {
                Callback<List<BuoyObservation>> callback = new BuoyObservationsCallback(configuration.getId(), countDown, buoys, observations);
                buoyDb.getObservations(configuration.getId(), 2, callback);
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying buoy configurations", t);
        }
    }

    private void update(List<Buoy> buoys, Map<String, List<BuoyObservation>> observations) {
        // set button click listeners, now that buoy reference has been updated
        addImageView.setOnClickListener(new AddRemoveButtonClickListener(getDisabledBuoys(buoys), true));
        removeImageView.setOnClickListener(new AddRemoveButtonClickListener(buoys, false));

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

        private BuoyListAdapter(List<Buoy> buoys, Map<String, List<BuoyObservation>> observations) {
            super(getActivity(), R.layout.listitem_buoy, new ArrayList<>(buoys));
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

            TextView nameView = (TextView) container.findViewById(R.id.stationname);
            TextView waveHeightView = (TextView) container.findViewById(R.id.waveheight);
            TextView windView = (TextView) container.findViewById(R.id.wind);
            ImageView waveChangeView = (ImageView) container.findViewById(R.id.wavechange);
            ImageView windChangeView = (ImageView) container.findViewById(R.id.windchange);
            ImageView waveMeterView = (ImageView) container.findViewById(R.id.wavemeter);

            nameView.setText(buoy.getName());

            BuoyObservation latest = !obs.isEmpty() ? obs.get(0) : null;
            BuoyObservation previous = obs.size() > 1 ? obs.get(1) : null;

            int parentWidth = parent.getWidth();
            RelativeLayout.LayoutParams waveMeterViewLayoutParams = (RelativeLayout.LayoutParams) waveMeterView.getLayoutParams();

            if (latest != null && latest.getWaveHeight() != null && latest.getDominantPeriod() != null) {
                double heightPercent = Math.min(MAX_WAVEHT, latest.getWaveHeight()) / MAX_WAVEHT;
                waveMeterViewLayoutParams.width = (int) Math.round(heightPercent * parentWidth / 2.0);
                ColorMapping colorMapping = findColorMapping(latest.getDominantPeriod());
                waveMeterView.setBackgroundResource(colorMapping.rect);
                waveHeightView.setText(String.format(FORMAT_WAVE, latest.getWaveHeight(), latest.getDominantPeriod()));
                waveChangeView.setImageResource(previous == null || previous.getWaveHeight() == null || previous.getWaveHeight().equals(latest.getWaveHeight())
                        ? 0 : (latest.getWaveHeight() >= previous.getWaveHeight()
                        ? R.drawable.ic_arrowup
                        : R.drawable.ic_arrowdown));
            } else {
                waveHeightView.setText("");
                waveChangeView.setImageResource(0);
                waveMeterViewLayoutParams.width = 0;
            }

            if (latest != null && latest.getWindGustSpeed() != null && latest.getWindDirection() != null) {
                windView.setText(String.format(FORMAT_WIND, latest.getWindGustSpeed(), latest.getWindDirection(), ConversionUtil.toDirection(latest.getWindDirection())));
                windChangeView.setImageResource(previous == null || previous.getWindGustSpeed() == null || previous.getWindGustSpeed().equals(latest.getWindGustSpeed())
                        ? 0 : (latest.getWindGustSpeed() >= previous.getWindGustSpeed() ? R.drawable.ic_arrowup : R.drawable.ic_arrowdown));
            } else {
                windView.setText("");
                windChangeView.setImageResource(0);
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