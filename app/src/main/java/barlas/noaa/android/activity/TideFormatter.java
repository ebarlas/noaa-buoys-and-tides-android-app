package barlas.noaa.android.activity;

import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.utils.ViewPortHandler;

import java.util.List;

public class TideFormatter implements ValueFormatter {

    private static final String FORMAT_LEVEL = "%.2f";

    private final int currentPosition;
    private final double currentLevel;
    private final List<TideLevel> tideLevels;

    public TideFormatter(int currentPosition, double currentLevel, List<TideLevel> tideLevels) {
        this.currentPosition = currentPosition;
        this.currentLevel = currentLevel;
        this.tideLevels = tideLevels;
    }

    @Override
    public String getFormattedValue(float value, Entry entry, int dataSetIndex, ViewPortHandler viewPortHandler) {
        if (entry.getXIndex() == currentPosition) {
            return String.format(FORMAT_LEVEL, currentLevel);
        }

        TideLevel level = tideLevels.get(entry.getXIndex());
        return level.getHigh() == null ? "" : String.format(FORMAT_LEVEL, level.getLevel());
    }
}
