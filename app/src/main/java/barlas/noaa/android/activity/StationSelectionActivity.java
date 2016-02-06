package barlas.noaa.android.activity;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.support.v7.app.AppCompatActivity;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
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
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;

public class StationSelectionActivity extends AppCompatActivity {

    private static final String EXTRA_STATIONS = "stations";

    private List<? extends Station> stations;
    private StationListAdapter<? extends Station> adapter;

    @Override
    @SuppressWarnings("unchecked")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        stations = (List<? extends Station>) getIntent().getSerializableExtra(EXTRA_STATIONS);
        adapter = new StationListAdapter<>(this, stations);

        setContentView(R.layout.activity_station_selection);
        ListView listView = (ListView) findViewById(R.id.list);
        listView.setAdapter(adapter);

        getSupportActionBar().setDisplayShowTitleEnabled(true);
        getSupportActionBar().setDisplayShowHomeEnabled(true);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setHomeAsUpIndicator(R.drawable.ic_clear_white_24dp);
        getSupportActionBar().setTitle("Stations");
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_dialog, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if(item.getItemId() == R.id.save) {
            Intent returnIntent = new Intent();
            returnIntent.putExtra(EXTRA_STATIONS, (Serializable) filter(stations, adapter.selected));
            setResult(Activity.RESULT_OK, returnIntent);
            finish();
            return true;
        }

        if (item.getItemId() == android.R.id.home) {
            Intent returnIntent = new Intent();
            setResult(Activity.RESULT_CANCELED, returnIntent);
            finish();
            return true;
        }

        return super.onOptionsItemSelected(item);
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

    class StationListAdapter<T extends Station> extends ArrayAdapter<T> {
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

            TextView nameView = (TextView) container.findViewById(R.id.txt_station_name);
            TextView descriptionView = (TextView) container.findViewById(R.id.txt_description);
            CheckBox checkBox = (CheckBox) container.findViewById(R.id.checkBox);

            checkBox.setOnCheckedChangeListener(null);
            checkBox.setChecked(selected.contains(position));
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
