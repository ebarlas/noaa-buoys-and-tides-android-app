
package barlas.noaa.android.activity;

import android.content.Context;
import android.widget.TextView;

import com.github.mikephil.charting.components.MarkerView;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.highlight.Highlight;

import java.util.Date;
import java.util.List;

import barlas.noaa.R;
import barlas.noaa.time.Timed;

public class FormatMarkerView extends MarkerView {

    private static final String FORMAT = "%1$.1f' at %2$tl:%2$tM %2$Tp";

    private final List<? extends Timed> times;
    private final TextView tvContent;

    public FormatMarkerView(Context context, int layoutResource, List<? extends Timed> times) {
        super(context, layoutResource);
        this.times = times;
        tvContent = (TextView) findViewById(R.id.tvContent);
    }

    @Override
    public void refreshContent(Entry e, Highlight highlight) {
        String formatted = String.format(FORMAT, e.getVal(), new Date(times.get(e.getXIndex()).getTime()));
        tvContent.setText(formatted);
    }

    @Override
    public int getXOffset(float xpos) {
        // this will center the marker-view horizontally
        return -(getWidth() / 2);
    }

    @Override
    public int getYOffset(float ypos) {
        // this will cause the marker-view to be above the selected value
        return -getHeight();
    }
}
