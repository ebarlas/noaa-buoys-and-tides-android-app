package barlas.noaa.android.activity;

import android.support.annotation.NonNull;

import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.utils.ViewPortHandler;

import java.util.List;

import barlas.noaa.tide.Tide;

public class TideFormatter implements ValueFormatter {

    private static final String FORMAT_LEVEL = "%.2f";

    private final int currentPosition;
    private final double currentLevel;
    @NonNull
    private final List<Tide> interpolation;

    public TideFormatter(int currentPosition, double currentLevel, @NonNull List<Tide> interpolation) {
        this.currentPosition = currentPosition;
        this.currentLevel = currentLevel;
        this.interpolation = interpolation;
    }

    @Override
    public String getFormattedValue(float value, Entry entry, int dataSetIndex, ViewPortHandler viewPortHandler) {
        int idx = entry.getXIndex();
        if (idx == currentPosition) {
            return String.format(FORMAT_LEVEL, currentLevel);
        }

        Tide level = interpolation.get(idx);
        Tide prev = idx == 0 ? null : interpolation.get(idx - 1);
        return prev == null || prev.isHigh() == level.isHigh() ? "" : String.format(FORMAT_LEVEL, level.getLevel());
    }
}
