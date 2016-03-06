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
import android.widget.TextView;

import com.github.mikephil.charting.animation.Easing;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.LimitLine;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import barlas.noaa.R;
import barlas.noaa.geolocation.GeoLocation;
import barlas.noaa.tide.TideStation;

public class TideRecyclerViewAdapter extends RecyclerView.Adapter<TideRecyclerViewAdapter.ViewHolder> {

    private static final String EXTRA_STATION = "station";

    private static final String FORMAT_TIME = "%1$ta %1$tl:%1$tM %1$Tp";

    private static final int TYPE_HEADER = 1;
    private static final int TYPE_TIDEGRAPH = 2;

    private static final String HTML_TIDE = "<a href=\"https://tidesandcurrents.noaa.gov/noaatidepredictions/NOAATidesFacade.jsp?Stationid=%s\">NOAA SITE</a>";

    private static final String FORMAT_DISTANCE = "%d miles";

    private final Context context;
    private final GeoLocation location;
    private final TideStation tideStation;
    private final List<TideLevel> tideLevels;
    private final TidePosition tidePosition;

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final View view;

        public ViewHolder(View view) {
            super(view);
            this.view = view;
        }
    }

    public TideRecyclerViewAdapter(Context context, GeoLocation location, TideStation station, TidePosition tidePosition, List<TideLevel> tideLevels) {
        this.context = context;
        this.location = location;
        this.tideStation = station;
        this.tideLevels = tideLevels;
        this.tidePosition = tidePosition;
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

        long now = System.currentTimeMillis();

        int currentPosition = TideLevel.find(tideLevels, now);

        LimitLine current = newNowLine(currentPosition);
        LimitLine prev = newTimeLine(TideLevel.find(tideLevels, tidePosition.getPrevious().getTime()), tidePosition.getPrevious().getTime());
        LimitLine next = newTimeLine(TideLevel.find(tideLevels, tidePosition.getNext().getTime()), tidePosition.getNext().getTime());

        LineChart chart = (LineChart) holder.view.findViewById(R.id.chart);
        chart.setDescription("");
        chart.setDrawGridBackground(false);
        chart.setTouchEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.getXAxis().setDrawAxisLine(false);
        chart.getXAxis().setDrawGridLines(false);
        chart.getXAxis().setDrawLabels(false);
        chart.getXAxis().addLimitLine(current);
        chart.getXAxis().addLimitLine(prev);
        chart.getXAxis().addLimitLine(next);
        chart.getAxisLeft().setStartAtZero(false);
        chart.getAxisLeft().setDrawZeroLine(false);
        chart.getAxisRight().setStartAtZero(false);
        chart.getAxisRight().setDrawZeroLine(false);

        ArrayList<String> xVals = new ArrayList<>();
        ArrayList<Entry> yVals = new ArrayList<>();
        for (int i = 0; i < tideLevels.size(); i++) {
            TideLevel tide = tideLevels.get(i);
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
        dataSet.setValueFormatter(new TideFormatter(currentPosition, tidePosition.getLevel(), tideLevels));

        LineData data = new LineData(xVals, dataSet);

        chart.setData(data);
        chart.animateX(1000, Easing.EasingOption.EaseInOutQuart);
    }

    @Override
    public int getItemCount() {
        return 1 + (tideLevels == null ? 0 : 1);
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
