package barlas.noaa.android.activity;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;

import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import barlas.noaa.geolocation.AlphabeticComparator;
import barlas.noaa.geolocation.GeoLocation;
import barlas.noaa.geolocation.NorthSouthComparator;
import barlas.noaa.geolocation.ProximityComparator;
import barlas.noaa.geolocation.SortOrder;
import barlas.noaa.geolocation.Station;

public class SortController<T extends Station> {

    /**
     * Preference bundle name.
     */
    private static final String PREFERENCES_PREFIX = "barlas.noaa.fragment.";

    /**
     * Preference sort-order key.
     */
    private static final String SORT_KEY = "sortOrder";

    private static final String MESSAGE_SORT_DIALOG = "Sort Preference";
    private static final String MESSAGE_BUTTON_OK = "OK";
    private static final String MESSAGE_BUTTON_CANCEL = "Cancel";
    private static final String[] MESSAGES_SORT_ORDER = {"Alphabetical", "North-South", "Proximity"};

    private final Context context;
    private final String preferencesName;
    private final GeoLocation location;
    private final String[] options;

    private SortOrder sortOrder;

    public SortController(Context context, String type, GeoLocation location) {
        this.context = context;
        this.preferencesName = PREFERENCES_PREFIX + type;
        this.location = location;
        this.options = location == null ? Arrays.copyOf(MESSAGES_SORT_ORDER, 2) : MESSAGES_SORT_ORDER;

        this.sortOrder = initialSortOrder();
        if (location == null && sortOrder == SortOrder.PROXIMITY) {
            sortOrder = SortOrder.NORTH_SOUTH;
        }
    }

    private SharedPreferences.Editor sortPreferencesEditor() {
        return sortPreferences().edit();
    }

    private SharedPreferences sortPreferences() {
        return context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE);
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

    public void sort(List<T> stations) {
        Collections.sort(stations, comparator());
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

    public void showSortDialog(final Runnable runnable) {
        final DialogCheckboxListener checkListener = new DialogCheckboxListener();

        new AlertDialog.Builder(context)
                .setTitle(MESSAGE_SORT_DIALOG)
                .setSingleChoiceItems(options, sortOrder.ordinal(), checkListener)
                .setPositiveButton(MESSAGE_BUTTON_OK, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int id) {
                        SortOrder update = SortOrder.values()[checkListener.selected];
                        if (sortOrder != update) {
                            setSortOrder(update);
                            runnable.run();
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

    class DialogCheckboxListener implements DialogInterface.OnClickListener {
        int selected;

        @Override
        public void onClick(DialogInterface dialog, int which) {
            selected = which;
        }
    }

}
