package barlas.noaa.android.activity;

import android.app.Activity;
import android.support.v4.app.Fragment;
import android.content.Intent;
import android.widget.Toast;

import java.io.Serializable;
import java.util.List;

import barlas.noaa.function.Consumer;

public class StationSelector<T> {

    /**
     * Add-activity request code.
     */
    private static final int REQUEST_ADD = 17;

    /**
     * Remove-activity request code.
     */
    private static final int REQUEST_REMOVE = 18;

    private static final String EXTRA_STATIONS = "stations";

    private static final String MESSAGE_STATIONS_ENABLED = "All stations are already enabled.";
    private static final String MESSAGE_STATIONS_DISABLED = "All stations are already disabled.";

    private final Consumer<List<T>> onAdd;
    private final Consumer<List<T>> onRemove;

    public StationSelector(Consumer<List<T>> onAdd, Consumer<List<T>> onRemove) {
        this.onAdd = onAdd;
        this.onRemove = onRemove;
    }

    @SuppressWarnings("unchecked")
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQUEST_ADD || requestCode == REQUEST_REMOVE) {
            if (resultCode == Activity.RESULT_OK) {
                List<T> stations = (List<T>) data.getSerializableExtra(EXTRA_STATIONS);
                if (requestCode == REQUEST_ADD) {
                    onAdd.accept(stations);
                } else {
                    onRemove.accept(stations);
                }
            }
        }
    }

    public void launchActivity(Fragment fragment, List<T> stations, boolean add) {
        if (stations.isEmpty()) {
            Toast.makeText(fragment.getActivity(), add ? MESSAGE_STATIONS_ENABLED : MESSAGE_STATIONS_DISABLED, Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(fragment.getActivity(), StationSelectionActivity.class);
        intent.putExtra(EXTRA_STATIONS, (Serializable) stations);
        fragment.startActivityForResult(intent, add ? REQUEST_ADD : REQUEST_REMOVE);
    }

}
