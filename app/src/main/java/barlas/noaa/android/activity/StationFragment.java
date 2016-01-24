package barlas.noaa.android.activity;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Fragment;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import java.io.Serializable;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import barlas.noaa.R;
import barlas.noaa.geolocation.AlphabeticComparator;
import barlas.noaa.geolocation.GeoLocation;
import barlas.noaa.geolocation.NorthSouthComparator;
import barlas.noaa.geolocation.ProximityComparator;
import barlas.noaa.geolocation.SortOrder;
import barlas.noaa.geolocation.Station;
import barlas.noaa.gps.LocationService;
import barlas.noaa.gps.LocationServiceLocator;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;

public abstract class StationFragment<T extends Station> extends Fragment {

    /**
     * Preference bundle name.
     */
    private static final String PREFERENCES_PREFIX = "barlas.noaa.fragment.";

    /**
     * Preference sort-order key.
     */
    private static final String SORT_KEY = "sortOrder";

    /**
     * Add-activity request code.
     */
    private static final int REQUEST_ADD = 17;

    /**
     * Remove-activity request code.
     */
    private static final int REQUEST_REMOVE = 18;

    private static final String EXTRA_STATIONS = "stations";

    private static final String MESSAGE_STATIONS_ENABLED = "All stations are already enabled!";
    private static final String MESSAGE_STATIONS_DISABLED = "All stations are already disabled!";
    private static final String MESSAGE_SORT_DIALOG = "Sort Preference";
    private static final String MESSAGE_BUTTON_OK = "OK";
    private static final String MESSAGE_BUTTON_CANCEL = "Cancel";
    private static final String[] MESSAGES_SORT_ORDER = {"Alphabetical", "North-South", "Proximity"};

    private final String preferencesName;

    protected SortOrder sortOrder;

    protected GeoLocation location;

    protected Logger logger;

    protected abstract void updateConfigurations(List<T> stations, boolean add);

    protected abstract void onSortChanged(SortOrder sortOrder);

    public StationFragment(String type) {
        preferencesName = PREFERENCES_PREFIX + type;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        logger = ((LoggerLocator) getActivity().getApplication()).logger();

        LocationService locationService = ((LocationServiceLocator) getActivity().getApplication()).locationService();
        Location loc = locationService.getLastBestLocation();
        location = loc == null ? null : new GeoLocation(loc.getLatitude(), loc.getLongitude());

        sortOrder = initialSortOrder();

        return null;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHasOptionsMenu(true);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.remove) {
            startStationSelectionActivity(getRenderedStations(), false);
            return true;
        }

        if (item.getItemId() == R.id.sort) {
            showSortDialog(getRenderedStations());
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    protected abstract List<T> getRenderedStations();

    @Override
    @SuppressWarnings("unchecked")
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_ADD || requestCode == REQUEST_REMOVE) {
            if (resultCode == Activity.RESULT_OK) {
                List<T> stations = (List<T>) data.getSerializableExtra(EXTRA_STATIONS);
                updateConfigurations(stations, requestCode == REQUEST_ADD);
            }
        }
    }

    protected void startStationSelectionActivity(List<T> stations, boolean add) {
        if (stations.isEmpty()) {
            Toast.makeText(getActivity(), add ? MESSAGE_STATIONS_ENABLED : MESSAGE_STATIONS_DISABLED, Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(getActivity(), StationSelectionActivity.class);
        intent.putExtra(EXTRA_STATIONS, (Serializable) stations);
        startActivityForResult(intent, add ? REQUEST_ADD : REQUEST_REMOVE);
    }

    private SharedPreferences.Editor sortPreferencesEditor() {
        return sortPreferences().edit();
    }

    private SharedPreferences sortPreferences() {
        return getActivity().getSharedPreferences(preferencesName, Context.MODE_PRIVATE);
    }

    private void setSortOrder(SortOrder sortOrder) {
        this.sortOrder = sortOrder;
        SharedPreferences.Editor editor = sortPreferencesEditor();
        editor.putString(SORT_KEY, sortOrder.name());
        editor.apply();
    }

    private SortOrder initialSortOrder() {
        try {
            return SortOrder.valueOf(sortPreferences().getString(SORT_KEY, null));
        } catch (Exception e) {
            return SortOrder.NORTH_SOUTH;
        }
    }

    protected void sort(List<T> buoys) {
        Collections.sort(buoys, comparator());
    }

    private Comparator<T> comparator() {
        if (sortOrder == SortOrder.ALPHABETICAL) {
            return new AlphabeticComparator<>();
        }
        if (sortOrder == SortOrder.NORTH_SOUTH) {
            return new NorthSouthComparator<>();
        }
        if (location == null) {
            return new AlphabeticComparator<>();
        }
        return new ProximityComparator<>(location);
    }

    View.OnClickListener newStationSelectionClickListener(List<T> stations, boolean add) {
        return new AddRemoveButtonClickListener(stations, add);
    }

    private class AddRemoveButtonClickListener implements View.OnClickListener {
        final List<T> stations;
        final boolean add;

        public AddRemoveButtonClickListener(List<T> stations, boolean add) {
            this.stations = stations;
            this.add = add;
        }

        @Override
        public void onClick(View v) {
            startStationSelectionActivity(stations, add);
        }
    }

    private class DialogCheckboxListener implements DialogInterface.OnClickListener {
        int selected;

        @Override
        public void onClick(DialogInterface dialog, int which) {
            selected = which;
        }
    }

    View.OnClickListener newSortSelectionClickListener(final List<T> stations) {
        return new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSortDialog(stations);
            }
        };
    }

    protected void showSortDialog(final List<T> stations) {
        final DialogCheckboxListener checkListener = new DialogCheckboxListener();

        new AlertDialog.Builder(getActivity())
                .setTitle(MESSAGE_SORT_DIALOG)
                .setSingleChoiceItems(MESSAGES_SORT_ORDER, sortOrder.ordinal(), checkListener)
                .setPositiveButton(MESSAGE_BUTTON_OK, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int id) {
                        SortOrder update = SortOrder.values()[checkListener.selected];
                        if (sortOrder != update) {
                            setSortOrder(update);
                            sort(stations);
                            onSortChanged(sortOrder);
                        }
                    }
                })
                .setNegativeButton(MESSAGE_BUTTON_CANCEL, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int id) {
                        // do nothing!
                    }
                })
                .create()
                .show();
    }


}
