package barlas.noaa.android.activity;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.WindowManager;

import com.github.mikephil.charting.animation.Easing;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.LimitLine;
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
import barlas.noaa.function.Callback;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;
import barlas.noaa.tide.Tide;
import barlas.noaa.tide.TideStation;
import barlas.noaa.tide.db.AsyncTideDb;
import barlas.noaa.tide.db.TideDbLocator;

public class TideGraphActivity extends Activity {

    private static final long WINDOW_BACK = TimeUnit.HOURS.toMillis(12);
    private static final long WINDOW_FORWARD = TimeUnit.DAYS.toMillis(4);
    private static final long GRAPH_TIME_INTERVAL = TimeUnit.MINUTES.toMillis(20);

    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("EEE d, h:mm a", Locale.ENGLISH);

    private static final String EXTRA_STATION = "station";

    private LineChart chart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        TideStation tideStation = (TideStation) getIntent().getSerializableExtra(EXTRA_STATION);

        AsyncTideDb tideDb = ((TideDbLocator) getApplication()).asyncTideDb();
        final Logger logger = ((LoggerLocator) getApplication()).logger();

        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);

        setContentView(R.layout.activity_tide_graph);

        FormatMarkerView markView = new FormatMarkerView(this, R.layout.custom_marker_view);

        chart = (LineChart) findViewById(R.id.chart);
        chart.setDrawGridBackground(false);
        chart.setMarkerView(markView);
        chart.setDescription(tideStation.getName());
        chart.setTouchEnabled(true);
        chart.setDragEnabled(true);
        chart.setScaleEnabled(true);
        chart.setDoubleTapToZoomEnabled(false);

        long now = System.currentTimeMillis();
        tideDb.getTides(tideStation.getId(), now - WINDOW_BACK, now + WINDOW_FORWARD, new Callback<List<Tide>>() {
            @Override
            public void onSuccess(List<Tide> tides) {
                if (tides.isEmpty()) return;

                Collections.reverse(tides);

                final List<TideLevel> tideLevels = TideLevel.convert(tides, GRAPH_TIME_INTERVAL);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        setState(tideLevels);
                    }
                });
            }

            @Override
            public void onError(Throwable t) {
                logger.error("error occurred querying tide", t);
            }
        });
    }

    private void setState(List<TideLevel> tideLevels) {
        LimitLine current = new LimitLine(TideLevel.find(tideLevels, System.currentTimeMillis()));
        current.setLineWidth(2f);
        current.enableDashedLine(10f, 10f, 0f);
        current.setLineColor(Color.rgb(233, 30, 99));

        chart.getAxisLeft().setStartAtZero(false);
        chart.getAxisRight().setStartAtZero(false);
        chart.setDrawGridBackground(false);
        chart.getXAxis().addLimitLine(current);
        chart.getLegend().setForm(Legend.LegendForm.LINE);
        chart.setHighlightPerTapEnabled(true);

        ArrayList<String> xVals = new ArrayList<>();
        ArrayList<Entry> yVals = new ArrayList<>();
        for (int i = 0; i < tideLevels.size(); i++) {
            TideLevel tide = tideLevels.get(i);
            xVals.add(DATE_FORMAT.format(new Date(tide.getTime())));
            yVals.add(new Entry((float)tide.getLevel(), i));
        }

        LineDataSet dataSet = new LineDataSet(yVals, "Water Height (feet)");
        dataSet.enableDashedLine(10f, 5f, 0f);
        dataSet.setColor(Color.BLACK);
        dataSet.setCircleColor(Color.BLACK);
        dataSet.setLineWidth(1f);
        dataSet.setCircleSize(0f);
        dataSet.setDrawCircleHole(false);
        dataSet.setValueTextSize(9f);
        dataSet.setFillAlpha(65);
        dataSet.setFillColor(Color.BLACK);
        dataSet.setDrawValues(false);

        LineData data = new LineData(xVals, dataSet);

        chart.setData(data);
        chart.animateX(2000, Easing.EasingOption.EaseInOutQuart);
    }

}
