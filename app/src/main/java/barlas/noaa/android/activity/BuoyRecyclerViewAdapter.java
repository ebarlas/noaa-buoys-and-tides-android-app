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
import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyMetric;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.geolocation.GeoLocation;
import barlas.noaa.units.ConversionUtil;

public class BuoyRecyclerViewAdapter extends RecyclerView.Adapter<BuoyRecyclerViewAdapter.ViewHolder> {

    private static final String EXTRA_BUOY = "buoy";
    private static final String EXTRA_METRIC = "metric";

    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("h:mm a", Locale.ENGLISH);

    private static final String HTML_BUOY = "<a href=\"http://www.ndbc.noaa.gov/station_page.php?station=%1$s\">NOAA SITE</a>";

    private static final String FORMAT_DATE = "%1$tb %1$te, %1$tl:%1$tM %1$Tp";
    private static final String FORMAT_WAVE_HEIGHT = "%.1f ft";
    private static final String FORMAT_WAVE_PERIOD = "%.1f sec";
    private static final String FORMAT_WIND_SPEED = "%.1f kts";
    private static final String FORMAT_DIRECTION = "%d° %s";
    private static final String FORMAT_TEMP = "%.1f° F";
    private static final String FORMAT_DISTANCE = "%d miles";

    private static final int TYPE_HEADER = 1;
    private static final int TYPE_TIME = 2;
    private static final int TYPE_GRAPH = 3;

    private final Context context;
    private final GeoLocation location;
    private final Buoy buoy;

    private List<BuoyObservation> observations;
    private BuoyObservation observation;
    private List<BuoyMetric> metrics;

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final View view;

        public ViewHolder(View view) {
            super(view);
            this.view = view;
        }
    }

    public BuoyRecyclerViewAdapter(Context context, GeoLocation location, Buoy buoy, List<BuoyObservation> observations) {
        this.context = context;
        this.location = location;
        this.buoy = buoy;
        updateObservations(observations);
    }

    public void updateObservations(List<BuoyObservation> observations) {
        if (!requiresRefresh(this.observations, observations)) {
            return;
        }

        this.observations = observations;
        this.observation = observations.isEmpty() ? null : observations.get(0);
        this.metrics = new ArrayList<>();
        if (observation != null) {
            for (BuoyMetric metric : BuoyMetric.values()) {
                Double value = metric.eval(observation);
                if (value != null) {
                    metrics.add(metric);
                }
            }
        }

        notifyDataSetChanged();
    }

    static boolean requiresRefresh(List<BuoyObservation> prev, List<BuoyObservation> next) {
        return prev == null || prev.isEmpty() || next.isEmpty() || prev.get(0).getTime() != next.get(0).getTime();
    }

    @Override
    public BuoyRecyclerViewAdapter.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        int resource = viewType == TYPE_HEADER
                ? R.layout.card_buoy_header
                : (viewType == TYPE_TIME ? R.layout.card_buoy_time : R.layout.card_buoy_metric);

        View v = LayoutInflater.from(parent.getContext()).inflate(resource, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public int getItemViewType(int position) {
        switch (position) {
            case 0:
                return TYPE_HEADER;
            case 1:
                return TYPE_TIME;
            default:
                return TYPE_GRAPH;
        }
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        if (position == 0) {
            onBindHeaderViewHolder(holder);
        } else if (position == 1) {
            onBindTimeViewHolder(holder);
        } else {
            onBindGraphViewHolder(holder, metrics.get(position - 2));
        }
    }

    private void onBindHeaderViewHolder(ViewHolder holder) {
        TextView linkView = (TextView) holder.view.findViewById(R.id.txt_station_link);
        linkView.setText(Html.fromHtml(String.format(HTML_BUOY, buoy.getId())));
        linkView.setMovementMethod(LinkMovementMethod.getInstance());

        TextView nameView = (TextView) holder.view.findViewById(R.id.txt_station_name);
        nameView.setText(buoy.getName());

        TextView distanceView = (TextView) holder.view.findViewById(R.id.txt_station_distance);
        distanceView.setText(location == null ? "" : String.format(FORMAT_DISTANCE, (int) Math.round(location.distanceTo(buoy))));

        TextView descriptionView = (TextView) holder.view.findViewById(R.id.txt_description);
        descriptionView.setText(buoy.getDescription());
    }

    private void onBindTimeViewHolder(ViewHolder holder) {
        long now = System.currentTimeMillis();

        TextView dateView = (TextView) holder.view.findViewById(R.id.date);
        dateView.setText(String.format(FORMAT_DATE, observation.getTime()));

        TextView timeView = (TextView) holder.view.findViewById(R.id.relativetime);
        timeView.setText(ConversionUtil.formatTimeAsHoursAndMinutes(now - observation.getTime()));
    }

    private void onBindGraphViewHolder(ViewHolder holder, final BuoyMetric metric) {
        holder.view.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(context, BuoyGraphActivity.class);
                intent.putExtra(EXTRA_BUOY, buoy);
                intent.putExtra(EXTRA_METRIC, metric);
                context.startActivity(intent);
            }
        });

        TextView metricValue = (TextView) holder.view.findViewById(R.id.txt_next_tide_time);
        TextView metricLabel = (TextView) holder.view.findViewById(R.id.txt_tide_level);
        ImageView imageView = (ImageView) holder.view.findViewById(R.id.img_next_tide);
        LineChart chart = (LineChart) holder.view.findViewById(R.id.chart);

        chart.setDescription("");
        chart.setTouchEnabled(false);
        chart.setDragEnabled(false);
        chart.setScaleEnabled(false);
        chart.setDoubleTapToZoomEnabled(false);
        chart.setDrawGridBackground(false);
        chart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        chart.getAxisLeft().setStartAtZero(false);
        chart.getAxisRight().setStartAtZero(false);
        chart.getLegend().setEnabled(false);
        chart.setHighlightPerTapEnabled(false);

        int streak = metric.countConsecutive(observations);
        imageView.setImageResource(streak == 0 ? 0 : (streak > 0 ? R.drawable.ic_arrowup : R.drawable.ic_arrowdown));
        metricLabel.setText(metric.title());

        if (metric == BuoyMetric.WAVE_HEIGHT) {
            metricValue.setText(String.format(FORMAT_WAVE_HEIGHT, observation.getWaveHeight()));
        } else if (metric == BuoyMetric.WAVE_DIRECTION) {
            metricValue.setText(String.format(FORMAT_DIRECTION, observation.getWaveDirection(), ConversionUtil.toDirection(observation.getWaveDirection())));
        } else if (metric == BuoyMetric.DOMINANT_PERIOD) {
            metricValue.setText(String.format(FORMAT_WAVE_PERIOD, observation.getDominantPeriod()));
        } else if (metric == BuoyMetric.AVERAGE_PERIOD) {
            metricValue.setText(String.format(FORMAT_WAVE_PERIOD, observation.getAveragePeriod()));
        } else if (metric == BuoyMetric.WIND_SPEED) {
            metricValue.setText(String.format(FORMAT_WIND_SPEED, observation.getWindSpeed()));
        } else if (metric == BuoyMetric.GUST_SPEED) {
            metricValue.setText(String.format(FORMAT_WIND_SPEED, observation.getWindGustSpeed()));
        } else if (metric == BuoyMetric.WIND_DIRECTION) {
            metricValue.setText(String.format(FORMAT_DIRECTION, observation.getWindDirection(), ConversionUtil.toDirection(observation.getWindDirection())));
        } else if (metric == BuoyMetric.AIR_TEMPERATURE) {
            metricValue.setText(String.format(FORMAT_TEMP, observation.getAirTemperature()));
        } else if (metric == BuoyMetric.WATER_TEMPERATURE) {
            metricValue.setText(String.format(FORMAT_TEMP, observation.getWaterTemperature()));
        }

        ArrayList<String> xVals = new ArrayList<>();
        for (int i = observations.size()-1; i >= 0; i--) {
            xVals.add(DATE_FORMAT.format(new Date(observations.get(i).getTime())));
        }

        int position = 0;
        ArrayList<Entry> entries = new ArrayList<>();
        for (int i = observations.size()-1; i >= 0; i--) {
            Double value = metric.eval(observations.get(i));
            if (value != null) {
                entries.add(new Entry(value.floatValue(), position++, xVals.get(i)));
            }
        }

        LineDataSet dataSet = new LineDataSet(entries, null);

        dataSet.setLineWidth(2.5f);
        dataSet.setCircleSize(4.5f);
        dataSet.setHighLightColor(Color.rgb(233, 30, 99));
        dataSet.setColor(Color.rgb(33, 150, 243));
        dataSet.setCircleColor(Color.rgb(33, 150, 243));
        dataSet.setDrawValues(false);

        chart.setData(new LineData(xVals, dataSet));
        chart.animateX(1000, Easing.EasingOption.EaseInOutQuart);
    }

    @Override
    public int getItemCount() {
        return metrics.size() + (observation == null ? 1 : 2);
    }

}
