package barlas.noaa.android.activity;

import android.app.Activity;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;

import barlas.noaa.R;
import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyMetric;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.db.AsyncBuoyDb;
import barlas.noaa.buoy.db.BuoyDbLocator;
import barlas.noaa.buoy.task.BuoyTask;
import barlas.noaa.buoy.task.BuoyTaskLocator;
import barlas.noaa.function.Callback;
import barlas.noaa.units.ConversionUtil;

public class BuoyActivity extends Activity {

    private static final String EXTRA_BUOY = "buoy";

    private static final String FORMAT_TIME = "%1$tb %1$te, %1$tl:%1$tM %1$Tp";
    private static final String FORMAT_WAVE_HEIGHT = "%.1f ft";
    private static final String FORMAT_WAVE_PERIOD = "%.1f sec";
    private static final String FORMAT_WIND_SPEED = "%.1f kts";
    private static final String FORMAT_DIRECTION = "%d° %s";
    private static final String FORMAT_TEMP = "%.1f° F";

    private AsyncBuoyDb buoyDb;
    private BuoyTask buoyTask;

    private ListView listView;

    private Buoy buoy;
    private Observer observer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_buoy);
        listView = (ListView) findViewById(R.id.list);

        buoyDb = ((BuoyDbLocator) getApplication()).asyncBuoyDb();
        buoyTask = ((BuoyTaskLocator) getApplication()).buoyTask();

        buoy = (Buoy) getIntent().getSerializableExtra(EXTRA_BUOY);
        observer = new Observer();

        buoyTask.register(observer);

        startReload();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        buoyTask.unregister(observer);
    }

    private void startReload() {
        buoyDb.getObservations(buoy.getId(), 10, new BuoyObservationsCallback());
    }

    class BuoyObservationsCallback implements Callback<List<BuoyObservation>> {
        @Override
        public void onSuccess(List<BuoyObservation> observations) {
            if (observations.isEmpty()) {
                return;
            }

            BuoyObservation observation = observations.get(0);

            final List<ObservationRow> rows = new ArrayList<>();
            rows.add(new ObservationRow(observations, null));

            for (BuoyMetric metric : BuoyMetric.values()) {
                Double value = metric.eval(observation);
                if (value != null) {
                    rows.add(new ObservationRow(observations, metric));
                }
            }

            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    listView.setAdapter(new BuoyObservationListAdapter(rows));
                }
            });
        }

        @Override
        public void onError(Throwable t) {

        }
    }

    class Observer implements Runnable {
        @Override
        public void run() {
            startReload();
        }
    }

    private static int getStreak(BuoyMetric metric, List<BuoyObservation> observations) {
        int streak = 0;

        Iterator<BuoyObservation> it = observations.iterator();
        double previous = metric.eval(it.next());

        Double next;
        while (it.hasNext() && (next = metric.eval(it.next())) != null) {
            if ((next < previous && streak >= 0) || (next == previous && streak > 0)) {
                streak++;
            } else if ((next > previous && streak <= 0) || (next == previous && streak < 0)) {
                streak--;
            } else {
                break;
            }

            previous = next;
        }

        return streak;
    }

    class ObservationRow {
        final List<BuoyObservation> observations;
        final BuoyMetric metric;

        ObservationRow(List<BuoyObservation> observations, BuoyMetric metric) {
            this.observations = observations;
            this.metric = metric;
        }
    }

    class BuoyObservationListAdapter extends ArrayAdapter<ObservationRow> {
        final List<ObservationRow> rows;

        BuoyObservationListAdapter(List<ObservationRow> rows) {
            super(BuoyActivity.this, R.layout.listitem_buoyobs, new ArrayList<>(rows));
            this.rows = rows;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ObservationRow row = rows.get(position);
            BuoyMetric metric = row.metric;
            BuoyObservation observation = row.observations.get(0);

            ViewGroup container;
            if (convertView == null) {
                container = (ViewGroup) LayoutInflater.from(getContext()).inflate(R.layout.listitem_buoyobs, null);
            } else {
                container = (ViewGroup) convertView;
            }

            TextView labelView = (TextView) container.findViewById(R.id.label);
            TextView metricView = (TextView) container.findViewById(R.id.metric);
            TextView consecutiveView = (TextView) container.findViewById(R.id.consecutive);
            ImageView iconView = (ImageView) container.findViewById(R.id.change);

            consecutiveView.setText("");
            iconView.setImageResource(0);

            int streak = metric == null ? 0 : getStreak(metric, row.observations);
            iconView.setImageResource(streak == 0 ? 0 : (streak > 0 ? R.drawable.ic_arrowup : R.drawable.ic_arrowdown));
            consecutiveView.setText(Math.abs(streak) <= 1 ? "" : Math.abs(streak) + "x");

            if (metric == null) {
                labelView.setText("Time:");
                metricView.setText(String.format(FORMAT_TIME, new Date(observation.getTime())));
            } else if (metric == BuoyMetric.WAVE_HEIGHT) {
                labelView.setText("Wave Height:");
                metricView.setText(String.format(FORMAT_WAVE_HEIGHT, observation.getWaveHeight()));
            } else if (metric == BuoyMetric.WAVE_DIRECTION) {
                labelView.setText("Wave Direction:");
                metricView.setText(String.format(FORMAT_DIRECTION, observation.getWaveDirection(), ConversionUtil.toDirection(observation.getWaveDirection())));
            } else if (metric == BuoyMetric.DOMINANT_PERIOD) {
                labelView.setText("Dominant Period:");
                metricView.setText(String.format(FORMAT_WAVE_PERIOD, observation.getDominantPeriod()));
            } else if (metric == BuoyMetric.AVERAGE_PERIOD) {
                labelView.setText("Average Period:");
                metricView.setText(String.format(FORMAT_WAVE_PERIOD, observation.getAveragePeriod()));
            } else if (metric == BuoyMetric.WIND_SPEED) {
                labelView.setText("Wind Speed:");
                metricView.setText(String.format(FORMAT_WIND_SPEED, observation.getWindSpeed()));
            } else if (metric == BuoyMetric.GUST_SPEED) {
                labelView.setText("Gust Speed:");
                metricView.setText(String.format(FORMAT_WIND_SPEED, observation.getWindGustSpeed()));
            } else if (metric == BuoyMetric.WIND_DIRECTION) {
                labelView.setText("Wind Direction:");
                metricView.setText(String.format(FORMAT_DIRECTION, observation.getWindDirection(), ConversionUtil.toDirection(observation.getWindDirection())));
            } else if (metric == BuoyMetric.AIR_TEMPERATURE) {
                labelView.setText("Air Temperature:");
                metricView.setText(String.format(FORMAT_TEMP, observation.getAirTemperature()));
            } else if (metric == BuoyMetric.WATER_TEMPERATURE) {
                labelView.setText("Water Temperature:");
                metricView.setText(String.format(FORMAT_TEMP, observation.getWaterTemperature()));
            }

            return container;
        }
    }

}
