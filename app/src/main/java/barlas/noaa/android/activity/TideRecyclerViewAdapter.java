package barlas.noaa.android.activity;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.support.v7.widget.RecyclerView;
import android.text.Html;
import android.text.method.LinkMovementMethod;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.github.mikephil.charting.animation.Easing;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.LimitLine;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import barlas.noaa.R;
import barlas.noaa.geolocation.GeoLocation;
import barlas.noaa.tide.Tide;
import barlas.noaa.tide.TideInterpolation;
import barlas.noaa.tide.TideStation;

public class TideRecyclerViewAdapter extends RecyclerView.Adapter<TideRecyclerViewAdapter.ViewHolder> {

    private static final String EXTRA_STATION = "station";

    private static final String FORMAT_TIDE = "%1$.2f ft @ %2$ta %2$tl:%2$tM %2$Tp";
    private static final String FORMAT_LEVEL = "%.2f ft";

    private static final String DATE_FORMAT = "EEE, h:mm a";

    private static final String LEGEND = "Water Surface Height (ft)";

    private static final int TYPE_HEADER = 1;
    private static final int TYPE_TIDEGRAPH = 2;

    private static final String HTML_TIDE = "<a href=\"https://tidesandcurrents.noaa.gov/noaatidepredictions/NOAATidesFacade.jsp?Stationid=%s\">NOAA SITE</a>";

    private static final String FORMAT_DISTANCE = "%d miles";

    private final Context context;
    private final GeoLocation location;
    private final TideStation tideStation;
    private final List<Tide> tides;
    private final List<TideLevel> tideLevels;
    private final Tide previousTide;
    private final Tide nextTide;

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final View view;

        public ViewHolder(View view) {
            super(view);
            this.view = view;
        }
    }

    public TideRecyclerViewAdapter(Context context, GeoLocation location, TideStation station, List<Tide> tides, List<TideLevel> tideLevels) {
        this.context = context;
        this.location = location;
        this.tideStation = station;
        this.tides = tides;
        this.tideLevels = tideLevels;
        this.nextTide = getNext(tides);
        this.previousTide = getPrevious(tides, nextTide);
    }

    @Override
    public TideRecyclerViewAdapter.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        int resource = viewType == TYPE_HEADER
                ? R.layout.card_tide_header
                : R.layout.card_tide_graph;
        View v = LayoutInflater.from(parent.getContext()).inflate(resource, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public int getItemViewType(int position) {
        switch (position) {
            case 0:
                return TYPE_HEADER;
            default:
                return TYPE_TIDEGRAPH;
        }
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        if (position == 0) {
            onBindHeaderViewHolder(holder);
        } else {
            onBindTideScrollViewHolder(holder);
        }
    }

    private void onBindHeaderViewHolder(ViewHolder holder) {
        TextView linkView = (TextView) holder.view.findViewById(R.id.txt_station_link);
        linkView.setText(Html.fromHtml(String.format(HTML_TIDE, tideStation.getId())));
        linkView.setMovementMethod(LinkMovementMethod.getInstance());

        TextView nameView = (TextView) holder.view.findViewById(R.id.txt_station_name);
        nameView.setText(tideStation.getName());

        TextView distanceView = (TextView) holder.view.findViewById(R.id.txt_station_distance);
        distanceView.setText(location == null ? "" : String.format(FORMAT_DISTANCE, (int) Math.round(location.distanceTo(tideStation))));

        TextView descriptionView = (TextView) holder.view.findViewById(R.id.txt_description);
        descriptionView.setText(tideStation.getDescription());
    }

    private void onBindTideScrollViewHolder(ViewHolder holder) {
        holder.view.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(context, TideGraphActivity.class);
                intent.putExtra(EXTRA_STATION, tideStation);
                context.startActivity(intent);
            }
        });

        TextView prevTideTimeView = (TextView) holder.view.findViewById(R.id.txt_prev_tide_time);
        prevTideTimeView.setText(String.format(FORMAT_TIDE, previousTide.getLevel(), new Date(previousTide.getTime())));

        TextView nextTideTimeView = (TextView) holder.view.findViewById(R.id.txt_next_tide_time);
        nextTideTimeView.setText(String.format(FORMAT_TIDE, nextTide.getLevel(), new Date(nextTide.getTime())));

        double range = nextTide.getLevel() - previousTide.getLevel();
        double levelPercent = TideInterpolation.level(previousTide.getTime(), nextTide.getTime(), System.currentTimeMillis());
        double level = previousTide.getLevel() + range * levelPercent;
        TextView currentTideTimeView = (TextView) holder.view.findViewById(R.id.txt_current_tide);
        currentTideTimeView.setText(String.format(FORMAT_LEVEL, level));

        ImageView currentTideImageView = (ImageView) holder.view.findViewById(R.id.img_current_tide);
        currentTideImageView.setImageResource(nextTide.isHigh() ? R.drawable.ic_arrowup : R.drawable.ic_arrowdown);

        LimitLine current = new LimitLine(TideLevel.find(tideLevels, System.currentTimeMillis()));
        current.setLineWidth(2f);
        current.enableDashedLine(10f, 10f, 0f);
        current.setLineColor(Color.rgb(233, 30, 99));

        LineChart chart = (LineChart) holder.view.findViewById(R.id.chart);
        chart.setDescription("");
        chart.setTouchEnabled(true);
        chart.setDragEnabled(true);
        chart.setScaleEnabled(true);
        chart.setDoubleTapToZoomEnabled(false);
        chart.getAxisLeft().setStartAtZero(false);
        chart.getAxisRight().setStartAtZero(false);
        chart.setDrawGridBackground(false);
        chart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        chart.getLegend().setEnabled(false);
        chart.setHighlightPerTapEnabled(true);
        chart.getXAxis().addLimitLine(current);

        SimpleDateFormat format = new SimpleDateFormat(DATE_FORMAT, Locale.ENGLISH);

        ArrayList<String> xVals = new ArrayList<>();
        ArrayList<Entry> yVals = new ArrayList<>();
        for (int i = 0; i < tideLevels.size(); i++) {
            TideLevel tide = tideLevels.get(i);
            xVals.add(format.format(new Date(tide.getTime())));
            yVals.add(new Entry((float)tide.getLevel(), i));
        }

        LineDataSet dataSet = new LineDataSet(yVals, LEGEND);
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
        chart.animateX(1000, Easing.EasingOption.EaseInOutQuart);
    }

    private static Tide getPrevious(List<Tide> tides, Tide next) {
        int index = next == null ? 0 : tides.indexOf(next);
        return index == 0 ? null : tides.get(index - 1);
    }

    private static Tide getNext(List<Tide> tides) {
        long now = System.currentTimeMillis();
        for (int i=0; i<tides.size(); i++) {
            Tide tide = tides.get(i);
            if (now < tide.getTime()) {
                return tide;
            }
        }

        return null;
    }

    @Override
    public int getItemCount() {
        return 1 + (tides.isEmpty() ? 0 : 1);
    }

}
