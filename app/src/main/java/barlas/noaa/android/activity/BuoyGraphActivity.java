package barlas.noaa.android.activity;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.SeekBar;
import android.widget.TextView;

import com.github.mikephil.charting.animation.Easing;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import barlas.noaa.R;
import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyMetric;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.db.AsyncBuoyDb;
import barlas.noaa.buoy.db.BuoyDbLocator;
import barlas.noaa.function.Callback;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;

public class BuoyGraphActivity extends Activity {

    private static final int DAYS_INIT = 3;

    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("EEE d, h:mm a", Locale.ENGLISH);

    private static final String EXTRA_BUOY = "buoy";
    private static final String EXTRA_METRIC = "metric";

    private static final String SAVE_DAYS = "days";

    private LineChart chart;
    private SeekBar seekBar;
    private TextView seekText;

    private Buoy buoy;
    private BuoyMetric metric;
    private Logger logger;
    private AsyncBuoyDb buoyDb;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        buoy = (Buoy) getIntent().getSerializableExtra(EXTRA_BUOY);
        metric = (BuoyMetric) getIntent().getSerializableExtra(EXTRA_METRIC);

        buoyDb = ((BuoyDbLocator) getApplication()).asyncBuoyDb();
        logger = ((LoggerLocator) getApplication()).logger();

        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);

        setContentView(R.layout.activity_buoygraph);

        int days = DAYS_INIT;
        if (savedInstanceState != null) {
            int val = savedInstanceState.getInt(SAVE_DAYS, -1);
            if (val != -1) {
                days = val;
            }
        }

        seekBar = (SeekBar) findViewById(R.id.seekbar);
        seekBar.setProgress(days - 1);
        seekBar.setOnSeekBarChangeListener(new SeekChangeListener());

        seekText = (TextView) findViewById(R.id.days);
        seekText.setText("" + days);

        FormatMarkerView markView = new FormatMarkerView(this, R.layout.custom_marker_view);

        chart = (LineChart) findViewById(R.id.chart);
        chart.setDrawGridBackground(false);
        chart.setMarkerView(markView);
        chart.setDescription(buoy.getName());
        chart.setTouchEnabled(true);
        chart.setDragEnabled(true);
        chart.setScaleEnabled(true);
        chart.setDoubleTapToZoomEnabled(false);

        buoyDb.getObservations(buoy.getId(), System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days), new ObsCallback());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(SAVE_DAYS, seekBar.getProgress() + 1);
    }

    class ObsCallback implements Callback<List<BuoyObservation>> {
        @Override
        public void onSuccess(final List<BuoyObservation> observations) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    showGraph(chart, observations);
                }
            });
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying buoy observations", t);
        }
    }

    class SeekChangeListener implements SeekBar.OnSeekBarChangeListener {
        @Override
        public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
            int days = seekBar.getProgress() + 1;
            seekText.setText("" + days);
        }

        @Override
        public void onStartTrackingTouch(SeekBar seekBar) {

        }

        @Override
        public void onStopTrackingTouch(SeekBar seekBar) {
            int days = seekBar.getProgress() + 1;
            seekText.setText("" + days);
            buoyDb.getObservations(buoy.getId(), System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days), new ObsCallback());
        }
    }

    public void showGraph(LineChart chart, List<BuoyObservation> observations) {
        // add data
        setData(chart, observations);

        chart.animateX(2000, Easing.EasingOption.EaseInOutQuart);

        // get the legend (only possible after setting data)
        Legend l = chart.getLegend();

        // modify the legend ...
        // l.setPosition(LegendPosition.LEFT_OF_CHART);
        l.setForm(Legend.LegendForm.LINE);
    }

    private void setData(LineChart chart, List<BuoyObservation> observations) {
        // descending to ascending
        Collections.reverse(observations);

        ArrayList<String> xVals = new ArrayList<>();
        for (int i = 0; i < observations.size(); i++) {
            xVals.add(DATE_FORMAT.format(new Date(observations.get(i).getTime())));
        }

        ArrayList<Entry> entries = new ArrayList<>();
        for (int i = 0; i < observations.size(); i++) {
            Double value = metric.eval(observations.get(i));
            if (value != null) {
                entries.add(new Entry(value.floatValue(), i, xVals.get(i)));
            }
        }

        LineDataSet dataSet = new LineDataSet(entries, getDescription());

        dataSet.setLineWidth(1.0f);
        dataSet.setCircleSize(3.0f);
        dataSet.setHighLightColor(Color.rgb(233, 30, 99));
        dataSet.setColor(Color.rgb(33, 150, 243));
        dataSet.setCircleColor(Color.rgb(33, 150, 243));
        dataSet.setValueTextSize(9f);
        dataSet.setDrawValues(observations.size() < 100);

        chart.highlightValues(null);
        chart.setData(new LineData(xVals, dataSet));
    }

    private String getDescription() {
        switch (metric) {
            case WIND_DIRECTION:
                return "Wind direction (coming from)";
            case WIND_SPEED:
                return "Wind speed (knots)";
            case GUST_SPEED:
                return "Wind gust speed (knots)";
            case WAVE_HEIGHT:
                return "Significant wave height (ft)";
            case WAVE_DIRECTION:
                return "Wave direction (coming from)";
            case DOMINANT_PERIOD:
                return "Dominant wave period (seconds)";
            case AVERAGE_PERIOD:
                return "Average wave period (seconds)";
            case AIR_TEMPERATURE:
                return "Air temperature (fahrenheit)";
            default:
                return "Water temperature (fahrenheit)";
        }
    }
}
