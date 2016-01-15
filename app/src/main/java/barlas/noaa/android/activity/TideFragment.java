package barlas.noaa.android.activity;

import android.os.Bundle;
import android.support.annotation.NonNull;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import barlas.noaa.R;
import barlas.noaa.function.Callback;
import barlas.noaa.function.CountDownCallback;
import barlas.noaa.geolocation.SortOrder;
import barlas.noaa.task.TaskListener;
import barlas.noaa.tide.Tide;
import barlas.noaa.tide.TideStation;
import barlas.noaa.tide.TideStations;
import barlas.noaa.tide.db.AsyncTideDb;
import barlas.noaa.tide.db.TideConfiguration;
import barlas.noaa.tide.db.TideDbLocator;
import barlas.noaa.tide.task.TideTask;
import barlas.noaa.tide.task.TideTaskLocator;

public class TideFragment extends StationFragment<TideStation> {

    private static final String FORMAT_TIDE = "%1$.2f ft @ %2$tl:%2$tM %2$Tp %3$s";
    private static final String FORMAT_DISTANCE = "(%d mi)";

    private TaskListener listener;

    private AsyncTideDb tideDb;
    private TideTask tideTask;

    private ListView listView;
    private ImageView addImageView;
    private ImageView removeImageView;
    private ImageView sortImageView;

    public TideFragment() {
        super("tide");
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        super.onCreateView(inflater, container, savedInstanceState);

        tideDb = ((TideDbLocator) getActivity().getApplication()).asyncTideDb();
        tideTask = ((TideTaskLocator) getActivity().getApplication()).tideTask();

        listener = new Listener();
        tideTask.register(listener);

        View layout = inflater.inflate(R.layout.fragment_tide, null);
        listView = (ListView) layout.findViewById(R.id.list);
        addImageView = (ImageView) layout.findViewById(R.id.add);
        removeImageView = (ImageView) layout.findViewById(R.id.remove);
        sortImageView = (ImageView) layout.findViewById(R.id.sort);

        startReload();

        return layout;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        tideTask.unregister(listener);
    }

    @Override
    protected void updateConfigurations(List<TideStation> stations, boolean add) {
        AtomicInteger countDown = new AtomicInteger(stations.size());
        for (TideStation station : stations) {
            tideDb.updateConfiguration(station.getId(), add, new TideConfigurationUpdateCallback(countDown, station.getId()));
        }
    }

    @Override
    protected void onSortChanged(SortOrder sortOrder) {
        ((ArrayAdapter)listView.getAdapter()).notifyDataSetChanged();
    }

    private void startReload() {
        tideDb.getConfigurations(true, new TideConfigurationCallback());
    }

    void setListAdapterInUiThread(final List<TideStation> stations, final Map<String, List<Tide>> tides) {
        getActivity().runOnUiThread(new Runnable() {
            @Override
            public void run() {
                listView.setAdapter(new TideListAdapter(stations, tides));
                listView.setOnItemClickListener(new StationClickListener(stations));
            }
        });
    }

    class StationClickListener implements AdapterView.OnItemClickListener {
        final List<TideStation> stations;

        StationClickListener(List<TideStation> stations) {
            this.stations = stations;
        }

        @Override
        public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
            startTideActivity(stations.get(position));
        }
    }

    private void startTideActivity(TideStation station) {

    }

    private static List<TideStation> getDisabledStations(List<TideStation> enabled) {
        List<TideStation> disabled = TideStations.getTideStations();

        Iterator<TideStation> it = disabled.iterator();
        while (it.hasNext()) {
            if (enabled.contains(it.next())) {
                it.remove();
            }
        }

        return disabled;
    }

    private static List<TideStation> getStations(List<TideConfiguration> configurations) {
        List<TideStation> stations = new ArrayList<>();
        for (TideConfiguration configuration : configurations) {
            stations.add(TideStations.getTideStation(configuration.getId()));
        }
        return stations;
    }

    class Listener implements TaskListener {
        @Override
        public void onStart() {

        }

        @Override
        public void onProgress(@NonNull String value) {
            startReload();
        }

        @Override
        public void onComplete() {

        }

        @Override
        public void onError() {

        }
    }

    class TideConfigurationUpdateCallback extends CountDownCallback<Void> {
        final String stationId;

        TideConfigurationUpdateCallback(AtomicInteger countDown, String stationId) {
            super(countDown);
            this.stationId = stationId;
        }

        @Override
        protected void onSuccess(Void v, boolean done) {
            logger.info("successfully updated enabled state for " + stationId);
            if (done) {
                startReload();
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred updating enabled state for " + stationId, t);
        }
    }

    class TideConfigurationCallback implements Callback<List<TideConfiguration>> {
        @Override
        public void onSuccess(List<TideConfiguration> configurations) {
            if (configurations.isEmpty()) {
                update(new ArrayList<TideStation>(), new HashMap<String, List<Tide>>());
                return;
            }

            long now = System.currentTimeMillis();

            AtomicInteger countDown = new AtomicInteger(configurations.size());

            List<TideStation> stations = getStations(configurations);
            sort(stations);

            Map<String, List<Tide>> observations = new ConcurrentHashMap<>();
            for (TideConfiguration configuration : configurations) {
                Callback<List<Tide>> callback = new TideCallback(configuration.getId(), countDown, stations, observations);
                tideDb.getTides(configuration.getId(), now, callback);
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying tide configurations", t);
        }
    }

    private void update(List<TideStation> stations, Map<String, List<Tide>> tides) {
        // set button click listeners, now that stations reference has been updated
        addImageView.setOnClickListener(newStationSelectionClickListener(getDisabledStations(stations), true));
        removeImageView.setOnClickListener(newStationSelectionClickListener(stations, false));
        sortImageView.setOnClickListener(newSortSelectionClickListener(stations));

        // update ui
        setListAdapterInUiThread(stations, tides);

        // initiate reload of tides (may be no-op)
        tideTask.start();
    }

    class TideCallback extends CountDownCallback<List<Tide>> {
        final String stationId;
        final List<TideStation> stations;
        final Map<String, List<Tide>> tides;

        TideCallback(String stationId, AtomicInteger countDown, List<TideStation> stations, Map<String, List<Tide>> tides) {
            super(countDown);
            this.stationId = stationId;
            this.stations = stations;
            this.tides = tides;
        }

        @Override
        public void onSuccess(List<Tide> list, boolean done) {
            tides.put(stationId, list);

            if (done) {
                update(stations, tides);
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying tides", t);
        }
    }

    class TideListAdapter extends ArrayAdapter<TideStation> {
        final List<TideStation> stations;
        final Map<String, List<Tide>> tides;

        private TideListAdapter(List<TideStation> stations, Map<String, List<Tide>> tides) {
            super(getActivity(), R.layout.listitem_tide, new ArrayList<>(stations));
            this.stations = stations;
            this.tides = tides;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            TideStation station = stations.get(position);
            List<Tide> list = tides.get(station.getId());

            ViewGroup container;
            if (convertView == null) {
                container = (ViewGroup) LayoutInflater.from(getContext()).inflate(R.layout.listitem_tide, null);
            } else {
                container = (ViewGroup) convertView;
            }

            TextView nameView = (TextView) container.findViewById(R.id.stationname);
            TextView levelView = (TextView) container.findViewById(R.id.tidelevel);
            TextView distanceView = (TextView) container.findViewById(R.id.stationdistance);
            ImageView changeView = (ImageView) container.findViewById(R.id.tidechange);

            nameView.setText(station.getName());
            distanceView.setText(location == null ? "" : String.format(FORMAT_DISTANCE, (int) Math.round(location.distanceTo(station))));

            if (list.isEmpty()) {
                levelView.setText("");
                changeView.setImageResource(0);
                return container;
            }

            Tide previous = list.get(0);
            Tide next = list.get(1);

            changeView.setImageResource(next.getLevel() > previous.getLevel() ? R.drawable.ic_arrowup : R.drawable.ic_arrowdown);
            levelView.setText(String.format(FORMAT_TIDE, next.getLevel(), new Date(next.getTime()), formatTime(next.getTime() - System.currentTimeMillis())));

            return container;
        }

    }

    private static String formatTime(long millis) {
        int minutes = (int) TimeUnit.MILLISECONDS.toMinutes(millis);
        int hours = (int) TimeUnit.MILLISECONDS.toHours(millis);
        minutes -= hours * TimeUnit.HOURS.toMinutes(1);

        if (hours == 0) {
            return "(" + minutes + " minutes)";
        }

        if (minutes == 0) {
            return "(" + hours + " hours)";
        }

        return "(" + hours + " hours, " + minutes + " minutes)";
    }

}