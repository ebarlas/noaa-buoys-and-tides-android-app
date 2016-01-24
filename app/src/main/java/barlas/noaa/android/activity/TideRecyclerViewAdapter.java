package barlas.noaa.android.activity;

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
import barlas.noaa.tide.TideStation;

public class TideRecyclerViewAdapter extends RecyclerView.Adapter<TideRecyclerViewAdapter.ViewHolder> {

    private static final String FORMAT_TIDE = "%1$.2f ft @ %2$tl:%2$tM %2$Tp";

    private static final String DATE_FORMAT = "EEE, h:mm a";

    private static final String LEGEND = "Water Surface Height (ft)";

    private static final int TYPE_HEADER = 1;
    private static final int TYPE_TIDEGRAPH = 2;

    private static final String HTML_TIDE = "<a href=\"https://tidesandcurrents.noaa.gov/noaatidepredictions/NOAATidesFacade.jsp?Stationid=%s\">NOAA SITE</a>";

    private static final String FORMAT_DISTANCE = "%d miles";

    private final GeoLocation location;
    private final TideStation tideStation;
    private final List<Tide> tides;
    private final Tide previous;
    private final Tide next;

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final View view;

        public ViewHolder(View view) {
            super(view);
            this.view = view;
        }
    }

    public TideRecyclerViewAdapter(GeoLocation location, TideStation station, List<Tide> tides) {
        this.location = location;
        this.tideStation = station;
        this.tides = tides;
        this.next = getNext(tides);
        this.previous = getPrevious(tides, next);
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
        TextView prevTideTimeView = (TextView) holder.view.findViewById(R.id.txt_prev_tide_time);
        prevTideTimeView.setText(String.format(FORMAT_TIDE, previous.getLevel(), new Date(previous.getTime())));

        ImageView prevTideImageView = (ImageView) holder.view.findViewById(R.id.img_prev_tide);
        prevTideImageView.setImageResource(previous.isHigh() ? R.drawable.ic_arrowup : R.drawable.ic_arrowdown);

        TextView nextTideTimeView = (TextView) holder.view.findViewById(R.id.txt_next_tide_time);
        nextTideTimeView.setText(String.format(FORMAT_TIDE, next.getLevel(), new Date(next.getTime())));

        ImageView nextTideImageView = (ImageView) holder.view.findViewById(R.id.img_next_tide);
        nextTideImageView.setImageResource(next.isHigh() ? R.drawable.ic_arrowup : R.drawable.ic_arrowdown);

        LimitLine lower = new LimitLine(tides.indexOf(previous));
        lower.setLineWidth(1f);
        lower.enableDashedLine(10f, 10f, 0f);

        LimitLine upper = new LimitLine(tides.indexOf(next));
        upper.setLineWidth(1f);
        upper.enableDashedLine(10f, 10f, 0f);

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
        chart.getXAxis().addLimitLine(lower);
        chart.getXAxis().addLimitLine(upper);

        SimpleDateFormat format = new SimpleDateFormat(DATE_FORMAT, Locale.ENGLISH);

        ArrayList<String> xVals = new ArrayList<>();
        ArrayList<Entry> yVals = new ArrayList<>();
        for (int i = 0; i < tides.size(); i++) {
            Tide tide = tides.get(i);
            xVals.add(format.format(new Date(tide.getTime())));
            yVals.add(new Entry((float)tide.getLevel(), i));
        }

        LineDataSet dataSet = new LineDataSet(yVals, LEGEND);
        dataSet.setDrawCubic(true);
        dataSet.setCubicIntensity(0.2f);
        dataSet.enableDashedLine(10f, 5f, 0f);
        dataSet.setColor(Color.BLACK);
        dataSet.setCircleColor(Color.BLACK);
        dataSet.setLineWidth(1f);
        dataSet.setCircleSize(3f);
        dataSet.setDrawCircleHole(false);
        dataSet.setValueTextSize(9f);
        dataSet.setFillAlpha(65);
        dataSet.setFillColor(Color.BLACK);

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
