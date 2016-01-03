package barlas.noaa.android.activity;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.support.v4.app.Fragment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
import barlas.noaa.function.CountDownCallback;
import barlas.noaa.geolocation.GeoLocation;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;
import barlas.noaa.units.ConversionUtil;

public class BuoyFragment extends Fragment {

    private static final String FORMAT_WAVE = "%.1f ft @ %.1f s";
    private static final String FORMAT_WIND = "%.1f kt @ %d° %s";
    private static final String FORMAT_TIME = "%d mins ago";
    private static final String FORMAT_DISTANCE = "%d miles away";

    private List<Buoy> buoys;
    private Map<String, List<BuoyObservation>> observations;
    private Observer observer;

    private AsyncBuoyDb buoyDb;
    private Logger logger;
    private BuoyTask buoyTask;

    private ListView listView;
    private ImageView imageView;
    private GeoLocation location;

    @Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
	}

	@Override
	public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        buoys = new CopyOnWriteArrayList<>();
        observations = new ConcurrentHashMap<>();
        observer = new Observer();

        buoyDb = ((BuoyDbLocator)getActivity().getApplication()).asyncBuoyDb();
        logger = ((LoggerLocator)getActivity().getApplication()).logger();
        buoyTask = ((BuoyTaskLocator)getActivity().getApplication()).buoyTask();

        location = getLastBestGeoLocation();

        buoyTask.start();
        buoyTask.register(observer);

        View layout = inflater.inflate(R.layout.fragment_buoy, null);
        listView = (ListView) layout.findViewById(R.id.list);
        imageView = (ImageView) layout.findViewById(R.id.add);

        buoyDb.getConfigurations(true, new BuoyConfigurationCallback());

		return layout;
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

    class AddButtonClickListener implements View.OnClickListener {
        @Override
        public void onClick(View v) {
            final List<String> buoyIds = new ArrayList<>();
            List<String> buoyNames = new ArrayList<>();
            for (Buoy buoy : Buoys.getBuoys()) {
                if (!buoys.contains(buoy)) {
                    buoyIds.add(buoy.getId());
                    buoyNames.add(buoy.getName());
                }
            }

            final Set<Integer> selectedItems = new HashSet<>();  // Where we track the selected items
            AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());
            builder.setTitle("Select Buoys")
                    .setMultiChoiceItems(buoyNames.toArray(new String[buoyNames.size()]), null,
                            new DialogInterface.OnMultiChoiceClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which, boolean isChecked) {
                                    if (isChecked) {
                                        // If the user checked the item, add it to the selected items
                                        selectedItems.add(which);
                                    } else if (selectedItems.contains(which)) {
                                        // Else, if the item is already in the array, remove it
                                        selectedItems.remove(Integer.valueOf(which));
                                    }
                                }
                            })
                    .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int id) {
                            if (selectedItems.isEmpty()) {
                                return;
                            }

                            AtomicInteger countDown = new AtomicInteger(selectedItems.size());
                            for (int index : selectedItems) {
                                final String buoyId = buoyIds.get(index);
                                buoyDb.updateConfiguration(new BuoyConfiguration(buoyId, true), new CountDownCallback<Void>(countDown) {
                                    @Override
                                    public void onSuccess(Void aVoid, boolean done) {
                                        logger.info("successfully enabled " + buoyId);
                                        if (done) {
                                            buoyTask.start();
                                        }
                                    }

                                    @Override
                                    public void onError(Throwable t) {
                                        logger.error("error occurred enabling " + buoyId, t);
                                    }
                                });
                            }
                        }
                    })
                    .setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int id) {}
                    });

            AlertDialog dialog = builder.create();
            dialog.show();
        }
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
            AtomicInteger countDown = new AtomicInteger(configurations.size());

            for (BuoyConfiguration configuration : configurations) {
                buoys.add(Buoys.getBuoy(configuration.getId()));
            }

            for (BuoyConfiguration configuration : configurations) {
                Callback<List<BuoyObservation>> callback = new BuoyObservationsCallback(configuration.getId(), countDown);
                buoyDb.getObservations(configuration.getId(), 2, callback);
            }

            imageView.setOnClickListener(new AddButtonClickListener());
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying buoy configurations", t);
        }
    }

    class BuoyObservationsCallback extends CountDownCallback<List<BuoyObservation>> {
        final String buoyId;

        BuoyObservationsCallback(String buoyId, AtomicInteger countDown) {
            super(countDown);
            this.buoyId = buoyId;
        }

        @Override
        public void onSuccess(List<BuoyObservation> list, boolean done) {
            observations.put(buoyId, list);

            if (done) {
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

            TextView nameView = (TextView) container.findViewById(R.id.stationname);
            TextView waveHeightView = (TextView) container.findViewById(R.id.waveheight);
            TextView windView = (TextView) container.findViewById(R.id.wind);
            TextView timeAgoView = (TextView) container.findViewById(R.id.timeago);
            TextView distanceView = (TextView) container.findViewById(R.id.distance);
            ImageView waveChangeView = (ImageView) container.findViewById(R.id.wavechange);
            ImageView windChangeView = (ImageView) container.findViewById(R.id.windchange);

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

    /**
     * http://stackoverflow.com/questions/1513485/how-do-i-get-the-current-gps-location-programmatically-in-android
     */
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