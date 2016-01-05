package barlas.noaa.android.activity;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.location.Location;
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
import barlas.noaa.geolocation.DistanceComparator;
import barlas.noaa.geolocation.GeoLocation;
import barlas.noaa.geolocation.StationNameComparator;
import barlas.noaa.gps.LocationService;
import barlas.noaa.gps.LocationServiceLocator;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;
import barlas.noaa.units.ConversionUtil;

public class BuoyFragment extends Fragment {

    private static final String EXTRA_BUOY = "buoy";

    private static final String FORMAT_WAVE = "%.1f ft @ %.1f s";
    private static final String FORMAT_WIND = "%.1f kt @ %d° %s";
    private static final String FORMAT_DISTANCE = "(%d mi)";

    private static final int MAX_ALPHA = 255;
    private static final int MIN_ALPHA = 25;
    private static final double MIN_PERIOD = 8;
    private static final double MAX_PERIOD = 18;
    private static final double MAX_WAVEHT = 20;

    private Observer observer;

    private AsyncBuoyDb buoyDb;
    private Logger logger;
    private BuoyTask buoyTask;
    private LocationService locationService;

    private ListView listView;
    private ImageView addImageView;
    private ImageView removeImageView;
    private GeoLocation location;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        buoyDb = ((BuoyDbLocator) getActivity().getApplication()).asyncBuoyDb();
        logger = ((LoggerLocator) getActivity().getApplication()).logger();
        buoyTask = ((BuoyTaskLocator) getActivity().getApplication()).buoyTask();
        locationService = ((LocationServiceLocator) getActivity().getApplication()).locationService();

        observer = new Observer();
        location = getLastBestGeoLocation();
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

    class AddButtonClickListener implements View.OnClickListener {
        final List<Buoy> buoys;

        public AddButtonClickListener(List<Buoy> buoys) {
            this.buoys = buoys;
        }

        @Override
        public void onClick(View v) {
            final List<Buoy> dialogBuoys = getDisabledBuoys(buoys);

            List<String> buoyNames = new ArrayList<>();
            for (Buoy buoy : dialogBuoys) {
                buoyNames.add(buoy.getName());
            }

            if (dialogBuoys.isEmpty()) {
                new AlertDialog.Builder(getActivity())
                        .setTitle("Add Buoys")
                        .setMessage("All buoys are enabled!")
                        .setPositiveButton("OK", null)
                        .create()
                        .show();
                return;
            }

            final DialogCheckboxListener checkListener = new DialogCheckboxListener();
            new AlertDialog.Builder(getActivity())
                    .setTitle("Add Buoys")
                    .setMultiChoiceItems(buoyNames.toArray(new String[buoyNames.size()]), null, checkListener)
                    .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int id) {
                            AtomicInteger countDown = new AtomicInteger(checkListener.selected.size());
                            for (int index : checkListener.selected) {
                                String buoyId = dialogBuoys.get(index).getId();
                                buoyDb.updateConfiguration(new BuoyConfiguration(buoyId, true), new BuoyConfigurationUpdateCallback(countDown, buoyId));
                            }
                        }
                    })
                    .setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int id) {
                        }
                    })
                    .create()
                    .show();
        }
    }

    private List<Buoy> getDisabledBuoys(List<Buoy> enabled) {
        List<Buoy> disabled = Buoys.getBuoys();
        sort(disabled);

        Iterator<Buoy> it = disabled.iterator();
        while (it.hasNext()) {
            if (enabled.contains(it.next())) {
                it.remove();
            }
        }

        return disabled;
    }

    class DialogCheckboxListener implements DialogInterface.OnMultiChoiceClickListener {
        final Set<Integer> selected = new HashSet<>();

        @Override
        public void onClick(DialogInterface dialog, int which, boolean isChecked) {
            if (isChecked) {
                // if the user checked the item, add it to the selected items
                selected.add(which);
            } else if (selected.contains(which)) {
                // else, if the item is already in the array, remove it
                selected.remove(Integer.valueOf(which));
            }
        }
    }

    class RemoveButtonClickListener implements View.OnClickListener {
        final List<Buoy> buoys;

        public RemoveButtonClickListener(List<Buoy> buoys) {
            this.buoys = buoys;
        }

        @Override
        public void onClick(View v) {
            List<String> buoyNames = new ArrayList<>();
            for (Buoy buoy : buoys) {
                buoyNames.add(buoy.getName());
            }

            if (buoyNames.isEmpty()) {
                new AlertDialog.Builder(getActivity())
                        .setTitle("Remove Buoys")
                        .setMessage("No buoys are enabled!")
                        .setPositiveButton("OK", null)
                        .create()
                        .show();
                return;
            }

            final DialogCheckboxListener checkListener = new DialogCheckboxListener();
            new AlertDialog.Builder(getActivity())
                    .setTitle("Remove Buoys")
                    .setMultiChoiceItems(buoyNames.toArray(new String[buoyNames.size()]), null, checkListener)
                    .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int id) {
                            AtomicInteger countDown = new AtomicInteger(checkListener.selected.size());
                            for (int index : checkListener.selected) {
                                String buoyId = buoys.get(index).getId();
                                buoyDb.updateConfiguration(new BuoyConfiguration(buoyId, false), new BuoyConfigurationUpdateCallback(countDown, buoyId));
                            }
                        }
                    })
                    .setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int id) {
                        }
                    })
                    .create()
                    .show();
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

            List<Buoy> buoys = new ArrayList<>();
            for (BuoyConfiguration configuration : configurations) {
                buoys.add(Buoys.getBuoy(configuration.getId()));
            }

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
        // sort buoys in preparation for display
        sort(buoys);

        // set button click listeners, now that buoy reference has been updated
        addImageView.setOnClickListener(new AddButtonClickListener(buoys));
        removeImageView.setOnClickListener(new RemoveButtonClickListener(buoys));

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
            TextView distanceView = (TextView) container.findViewById(R.id.distance);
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
                double periodPercent = (Math.min(MAX_PERIOD, Math.max(MIN_PERIOD, latest.getDominantPeriod())) - MIN_PERIOD) / (MAX_PERIOD - MIN_PERIOD);
                int width = (int) Math.round(heightPercent * parentWidth / 2.0);
                int alpha = MIN_ALPHA + (int) Math.round(periodPercent * (MAX_ALPHA - MIN_ALPHA));
                waveMeterViewLayoutParams.width = width;
                waveMeterView.getBackground().setAlpha(alpha);
                waveHeightView.setText(String.format(FORMAT_WAVE, latest.getWaveHeight(), latest.getDominantPeriod()));
                waveChangeView.setImageResource(previous == null || previous.getWaveHeight() == null
                        ? 0 : (latest.getWaveHeight() >= previous.getWaveHeight() ? R.drawable.ic_arrowup : R.drawable.ic_arrowdown));
            } else {
                waveHeightView.setText("");
                waveChangeView.setImageResource(0);
                waveMeterViewLayoutParams.width = 0;
            }

            if (latest != null && latest.getWindGustSpeed() != null && latest.getWindDirection() != null) {
                windView.setText(String.format(FORMAT_WIND, latest.getWindGustSpeed(), latest.getWindDirection(), ConversionUtil.toDirection(latest.getWindDirection())));
                windChangeView.setImageResource(previous == null || previous.getWindGustSpeed() == null
                        ? 0 : (latest.getWindGustSpeed() >= previous.getWindGustSpeed() ? R.drawable.ic_arrowup : R.drawable.ic_arrowdown));
            } else {
                windView.setText("");
                windChangeView.setImageResource(0);
            }

            if (location != null) {
                double distance = location.distanceTo(buoy);
                distanceView.setText(String.format(FORMAT_DISTANCE, (int) Math.round(distance)));
            } else {
                distanceView.setText("");
            }

            return container;
        }

    }

    private void sort(List<Buoy> buoys) {
        Collections.sort(buoys, comparator());
    }

    private Comparator<Buoy> comparator() {
        return location == null
                ? new StationNameComparator<Buoy>()
                : new DistanceComparator<Buoy>(location);
    }

    private GeoLocation getLastBestGeoLocation() {
        Location location = locationService.getLastBestLocation();
        return location == null ? null : new GeoLocation(location.getLatitude(), location.getLongitude());
    }

}