package barlas.noaa.android.activity;

import android.content.Context;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.support.v4.app.Fragment;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.FrameLayout;
import android.widget.FrameLayout.LayoutParams;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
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
import barlas.noaa.geolocation.GeoLocation;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;
import barlas.noaa.units.ConversionUtil;

public class BuoyFragment extends Fragment {

    private static final String FORMAT_WAVE = "%.1f ft @ %.1f s";
    private static final String FORMAT_WIND = "%.1f kt @ %d° %s";
    private static final String FORMAT_TIME = "%d mins ago";
    private static final String FORMAT_DISTANCE = "%d miles away";
    private static final String FORMAT_ID = "(%s)";

    private AtomicInteger countDown;
    private List<Buoy> buoys;
    private Map<String, List<BuoyObservation>> observations;
    private Observer observer;

    private AsyncBuoyDb buoyDb;
    private Logger logger;
    private BuoyTask buoyTask;

    private ListView listView;
    private GeoLocation location;

    @Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
	}

	@Override
	public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        countDown = new AtomicInteger();
        buoys = new CopyOnWriteArrayList<>();
        observations = new ConcurrentHashMap<>();
        observer = new Observer();

        buoyDb = ((BuoyDbLocator)getActivity().getApplication()).asyncBuoyDb();
        logger = ((LoggerLocator)getActivity().getApplication()).logger();
        buoyTask = ((BuoyTaskLocator)getActivity().getApplication()).buoyTask();

        location = getLastBestGeoLocation();

        buoyTask.start();
        buoyTask.register(observer);

        int margin = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 8, getResources().getDisplayMetrics());

        LayoutParams params = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
        params.setMargins(margin, margin, margin, margin);

        listView = new ListView(getActivity());
        listView.setLayoutParams(params);
        listView.setBackgroundResource(R.drawable.background_card);

        FrameLayout fl = new FrameLayout(getActivity());
        fl.setLayoutParams(params);
		fl.addView(listView);

        buoyDb.getConfigurations(true, new BuoyConfigurationCallback());

		return fl;
	}

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        buoyTask.unregister(observer);
    }

    void setListAdapterInUiThread() {
        getActivity().runOnUiThread(new Runnable() {
            @Override
            public void run() {
                listView.setAdapter(new BuoyListAdapter());
            }
        });
    }

    class Observer implements Runnable {
        @Override
        public void run() {
            setListAdapterInUiThread();
        }
    }

    class BuoyConfigurationCallback implements Callback<List<BuoyConfiguration>> {
        @Override
        public void onSuccess(List<BuoyConfiguration> configurations) {
            countDown.set(configurations.size());

            for (BuoyConfiguration configuration : configurations) {
                buoys.add(Buoys.getBuoy(configuration.getId()));
            }

            for (BuoyConfiguration configuration : configurations) {
                Callback<List<BuoyObservation>> callback = new BuoyObservationsCallback(configuration.getId());
                buoyDb.getObservations(configuration.getId(), 2, callback);
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying buoy configurations", t);
        }
    }

    class BuoyObservationsCallback implements Callback<List<BuoyObservation>> {
        final String buoyId;

        BuoyObservationsCallback(String buoyId) {
            this.buoyId = buoyId;
        }

        @Override
        public void onSuccess(List<BuoyObservation> list) {
            observations.put(buoyId, list);

            if (countDown.decrementAndGet() == 0) {
                setListAdapterInUiThread();
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying buoy observations", t);
        }
    }

	class BuoyListAdapter extends ArrayAdapter<Buoy> {
		private BuoyListAdapter() {
			super(getActivity(), R.layout.listitem_buoy, new ArrayList<>(buoys));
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

            TextView idView = (TextView) container.findViewById(R.id.stationid);
            TextView nameView = (TextView) container.findViewById(R.id.stationname);
            TextView waveHeightView = (TextView) container.findViewById(R.id.waveheight);
            TextView windView = (TextView) container.findViewById(R.id.wind);
            TextView timeAgoView = (TextView) container.findViewById(R.id.timeago);
            TextView distanceView = (TextView) container.findViewById(R.id.distance);
            ImageView waveChangeView = (ImageView) container.findViewById(R.id.wavechange);
            ImageView windChangeView = (ImageView) container.findViewById(R.id.windchange);

            idView.setText(String.format(FORMAT_ID, buoy.getId()));
            nameView.setText(buoy.getName());

            BuoyObservation latest = !obs.isEmpty() ? obs.get(0) : null;
            BuoyObservation previous = obs.size() > 1 ? obs.get(1) : null;

            if (latest != null && latest.getWaveHeight() != null && latest.getDominantPeriod() != null) {
                waveHeightView.setText(String.format(FORMAT_WAVE, latest.getWaveHeight(), latest.getDominantPeriod()));
                waveChangeView.setImageResource(previous == null || previous.getWaveHeight() == null
                        ? 0 : (latest.getWaveHeight() >= previous.getWaveHeight() ? R.drawable.ic_arrowup : R.drawable.ic_arrowdown));
            } else {
                waveHeightView.setText("");
                waveChangeView.setImageResource(0);
            }

            if (latest != null && latest.getWindGustSpeed() != null && latest.getWindDirection() != null) {
                windView.setText(String.format(FORMAT_WIND, latest.getWindGustSpeed(), latest.getWindDirection(), ConversionUtil.toDirection(latest.getWindDirection())));
                windChangeView.setImageResource(previous == null || previous.getWindGustSpeed() == null
                        ? 0 : (latest.getWindGustSpeed() >= previous.getWindGustSpeed() ? R.drawable.ic_arrowup : R.drawable.ic_arrowdown));
            } else {
                windView.setText("");
                windChangeView.setImageResource(0);
            }

            if (latest != null) {
                long minsAgo = TimeUnit.MILLISECONDS.toMinutes(System.currentTimeMillis() - latest.getTime());
                timeAgoView.setText(String.format(FORMAT_TIME, minsAgo));
            }

            if (location != null) {
                double distance = location.distanceTo(buoy);
                distanceView.setText(String.format(FORMAT_DISTANCE, (int)Math.round(distance)));
            }

			return container;
		}

	}

    private GeoLocation getLastBestGeoLocation() {
        Location location = getLastBestLocation();
        return location == null ? null : new GeoLocation(location.getLatitude(), location.getLongitude());
    }

    private Location getLastBestLocation() {
        LocationManager locationManager = (LocationManager) getActivity().getSystemService(Context.LOCATION_SERVICE);

        Location locationGPS = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        Location locationNet = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);

        long GPSLocationTime = 0;
        if (null != locationGPS) { GPSLocationTime = locationGPS.getTime(); }

        long NetLocationTime = 0;

        if (null != locationNet) {
            NetLocationTime = locationNet.getTime();
        }

        if ( 0 < GPSLocationTime - NetLocationTime ) {
            return locationGPS;
        }
        else {
            return locationNet;
        }
    }

}