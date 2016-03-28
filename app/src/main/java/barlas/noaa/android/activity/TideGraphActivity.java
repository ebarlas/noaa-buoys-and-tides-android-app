package barlas.noaa.android.activity;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.WindowManager;

import com.github.mikephil.charting.animation.Easing;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.LimitLine;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

import barlas.noaa.R;
import barlas.noaa.function.AbstractCallback;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;
import barlas.noaa.tide.Tide;
import barlas.noaa.tide.TideStation;
import barlas.noaa.tide.db.AsyncTideDb;
import barlas.noaa.tide.db.TideDbLocator;

public class TideGraphActivity extends Activity {

    private static final long WINDOW_BACK = TimeUnit.HOURS.toMillis(18);
    private static final long WINDOW_FORWARD = TimeUnit.DAYS.toMillis(7);

    private static final long INTERPOLATION_INTERVAL = TimeUnit.MINUTES.toMillis(20);
    private static final long MAX_VISIBLE_RANGE = TimeUnit.DAYS.toMillis(1);

    private static final String FORMAT_TIME = "%1$ta %1$tl:%1$tM %1$Tp";

    private static final String EXTRA_STATION = "station";

    private LineChart chart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        TideStation tideStation = (TideStation) getIntent().getSerializableExtra(EXTRA_STATION);

        AsyncTideDb tideDb = ((TideDbLocator) getApplication()).asyncTideDb();
        Logger logger = ((LoggerLocator) getApplication()).logger();

        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);

        setContentView(R.layout.activity_tide_graph);

        FormatMarkerView markView = new FormatMarkerView(this, R.layout.custom_marker_view);

        chart = (LineChart) findViewById(R.id.chart);
        chart.setDrawGridBackground(false);
        chart.setDescription("");
        chart.setTouchEnabled(true);
        chart.setHighlightPerTapEnabled(true);
        chart.setMarkerView(markView);
        chart.setDragEnabled(true);
        chart.setScaleEnabled(true);
        chart.setDoubleTapToZoomEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.getXAxis().setDrawAxisLine(false);
        chart.getXAxis().setDrawGridLines(false);
        chart.getXAxis().setDrawLabels(false);
        chart.getAxisLeft().setStartAtZero(false);
        chart.getAxisLeft().setDrawZeroLine(false);
        chart.getAxisRight().setStartAtZero(false);
        chart.getAxisRight().setDrawZeroLine(false);

        long now = System.currentTimeMillis();

        // query tides over window from recent past to future
        tideDb.getTides(tideStation.getId(), now - WINDOW_BACK, now + WINDOW_FORWARD, new AbstractCallback<List<Tide>>(logger) {
            @Override
            public void onSuccess(List<Tide> tides) {
                onTides(tides);
            }
        });
    }

    private void onTides(final List<Tide> tides) {
        // descending -> ascending
        Collections.reverse(tides);

        // estimate current tide position based on surrounding low/high
        final TideNow now = TideNow.newInstance(tides);
        if (now == null) {
            return;
        }

        // interpolate over entire range from db
        final List<Tide> interpolation = Tide.interpolate(tides, INTERPOLATION_INTERVAL);

        // display graph!
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                setState(now, tides, interpolation);
            }
        });
    }

    private void setState(TideNow now, List<Tide> tides, List<Tide> interpolations) {
        int currentPosition = Tide.find(interpolations, System.currentTimeMillis());

        // draw vertical now line
        chart.getXAxis().addLimitLine(newNowLine(currentPosition));

        ArrayList<String> xVals = new ArrayList<>();
        ArrayList<Entry> yVals = new ArrayList<>();
        for (int i = 0; i < interpolations.size(); i++) {
            Tide tide = interpolations.get(i);
            xVals.add("");
            yVals.add(new Entry((float)tide.getLevel(), i));
        }

        LineDataSet dataSet = new LineDataSet(yVals, "");
        dataSet.enableDashedLine(10f, 5f, 0f);
        dataSet.setColor(Color.BLACK);
        dataSet.setCircleColor(Color.BLACK);
        dataSet.setLineWidth(1f);
        dataSet.setCircleRadius(0f);
        dataSet.setDrawCircleHole(false);
        dataSet.setValueTextSize(11f);
        dataSet.setFillAlpha(65);
        dataSet.setFillColor(Color.BLACK);
        dataSet.setDrawValues(true);
        dataSet.setValueFormatter(new TideFormatter(currentPosition, now.getNow().getLevel(), interpolations));

        // draw vertical time lines
        for (int i=0; i<tides.size()-1; i++) {
            Tide tide = tides.get(i);
            chart.getXAxis().addLimitLine(newTimeLine(Tide.find(interpolations, tide.getTime()), tide.getTime()));
        }

        chart.setData(new LineData(xVals, dataSet));
        chart.setVisibleXRangeMaximum(MAX_VISIBLE_RANGE / INTERPOLATION_INTERVAL);
        chart.animateX(1500, Easing.EasingOption.EaseInOutQuart);
    }

    private static LimitLine newNowLine(int position) {
        LimitLine line = new LimitLine(position);
        line.setLineWidth(2f);
        line.enableDashedLine(10f, 10f, 0f);
        line.setLineColor(Color.rgb(233, 30, 99));
        line.setTextSize(11f);
        line.setTextColor(Color.BLACK);
        line.setLabel(String.format(FORMAT_TIME, new Date()));
        line.setLabelPosition(LimitLine.LimitLabelPosition.RIGHT_TOP);
        return line;
    }

    private static LimitLine newTimeLine(int position, long time) {
        LimitLine line = new LimitLine(position);
        line.setLineWidth(1f);
        line.setLineColor(Color.LTGRAY);
        line.setTextSize(11f);
        line.setTextColor(Color.BLACK);
        line.setLabel(String.format(FORMAT_TIME, new Date(time)));
        line.setLabelPosition(LimitLine.LimitLabelPosition.RIGHT_BOTTOM);
        return line;
    }

}
