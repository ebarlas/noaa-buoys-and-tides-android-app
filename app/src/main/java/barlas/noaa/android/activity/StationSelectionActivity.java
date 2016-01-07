package barlas.noaa.android.activity;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ListView;
import android.widget.TextView;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import barlas.noaa.R;
import barlas.noaa.geolocation.Station;

public class StationSelectionActivity extends Activity {

    private static final String EXTRA_STATIONS = "stations";

    @Override
    @SuppressWarnings("unchecked")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final List<? extends Station> stations = (List<? extends Station>) getIntent().getSerializableExtra(EXTRA_STATIONS);
        final StationListAdapter<? extends Station> adapter = new StationListAdapter<>(this, stations);

        setContentView(R.layout.activity_station_selection);
        ListView listView = (ListView) findViewById(R.id.list);
        listView.setAdapter(adapter);

        TextView okText = (TextView) findViewById(R.id.ok);
        TextView cancelText = (TextView) findViewById(R.id.cancel);

        okText.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent returnIntent = new Intent();
                returnIntent.putExtra(EXTRA_STATIONS, (Serializable) filter(stations, adapter.selected));
                setResult(Activity.RESULT_OK, returnIntent);
                finish();
            }
        });

        cancelText.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent returnIntent = new Intent();
                setResult(Activity.RESULT_CANCELED, returnIntent);
                finish();
            }
        });
    }

    private static <T> List<T> filter(List<T> list, Set<Integer> selected) {
        List<T> result = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            if (selected.contains(i)) {
                result.add(list.get(i));
            }
        }
        return result;
    }

    private static class StationListAdapter<T extends Station> extends ArrayAdapter<T> {
        final List<T> items;
        final Set<Integer> selected;

        StationListAdapter(Context context, List<T> objects) {
            super(context, R.layout.listitem_station, objects);
            this.items = objects;
            this.selected = new HashSet<>();
        }

        @Override
        public View getView(final int position, View convertView, ViewGroup parent) {
            Station station = items.get(position);

            ViewGroup container;
            if (convertView == null) {
                container = (ViewGroup) LayoutInflater.from(getContext()).inflate(R.layout.listitem_station, null);
            } else {
                container = (ViewGroup) convertView;
            }

            TextView nameView = (TextView) container.findViewById(R.id.stationname);
            TextView descriptionView = (TextView) container.findViewById(R.id.description);
            CheckBox checkBox = (CheckBox) container.findViewById(R.id.checkBox);

            nameView.setText(station.getName());
            descriptionView.setText(station.getDescription());

            checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    if (isChecked) {
                        selected.add(position);
                    } else {
                        selected.remove(position);
                    }
                }
            });

            return container;
        }

    }

}
