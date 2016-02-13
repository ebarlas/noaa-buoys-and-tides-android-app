package barlas.noaa.buoy.client.http;

import android.support.annotation.NonNull;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.units.ConversionUtil;

/**
 * Parser for buoy observation text stream.
 */
public class BuoyObservationParser {

    /**
     * Metric and unit lines begin with a pound sign (#)
     */
    private static final String HEADER_LINE = "#";

    /**
     * Whitespace separates columns
     */
    private static final Pattern SPLIT_PATTERN = Pattern.compile("\\s+");

    /**
     * Unknown values are denoted with this symbol
     */
    private static final String UNKNOWN = "MM";

    private static final String YEAR = "YY";
    private static final String YEAR2 = "YYYY";
    private static final String MONTH = "MM";
    private static final String DAY = "DD";
    private static final String HOUR = "hh";
    private static final String MINUTE = "mm";
    private static final String WIND_DIR = "WDIR";
    private static final String WIND_DIR2 = "WD";
    private static final String WIND_SPD = "WSPD";
    private static final String GUST_SPD = "GST";
    private static final String WV_HGHT = "WVHT";
    private static final String WV_DIR = "MWD";
    private static final String DOM_PRD = "DPD";
    private static final String AVE_PRD = "APD";
    private static final String AIR_TMP = "ATMP";
    private static final String WATER_TMP = "WTMP";

    public static @NonNull List<BuoyObservation> parse(@NonNull InputStream inputStream) throws IOException {
        // buffered reader for line buffering
        BufferedReader in = new BufferedReader(new InputStreamReader(inputStream));

        // read first line, classify based on # character
        String keyLine = in.readLine();

        // if contains #, read unit line and strip away leading char
        if (keyLine.startsWith(HEADER_LINE)) {
            // verify units line follows key line
            String units = in.readLine();
            assertThat(units != null && units.startsWith(HEADER_LINE), "invalid column units line: " + units);

            // strip away # from key line
            keyLine = keyLine.substring(1);
        }

        // header positions
        String[] headers = SPLIT_PATTERN.split(keyLine);
        int posYear = findRequired(headers, YEAR, YEAR2);
        int posMonth = findRequired(headers, MONTH);
        int posDay = findRequired(headers, DAY);
        int posHour = findRequired(headers, HOUR);
        int posMin = findRequired(headers, MINUTE);
        Integer posWindDir = find(headers, WIND_DIR, WIND_DIR2);
        Integer posWindSpd = find(headers, WIND_SPD);
        Integer posGustSpd = find(headers, GUST_SPD);
        Integer posWaveHt = find(headers, WV_HGHT);
        Integer posWaveDir = find(headers, WV_DIR);
        Integer posDomPer = find(headers, DOM_PRD);
        Integer posAvePer = find(headers, AVE_PRD);
        Integer posAirTemp = find(headers, AIR_TMP);
        Integer posWaterTemp = find(headers, WATER_TMP);

        List<BuoyObservation> list = new ArrayList<>();

        String line;
        while((line = in.readLine()) != null) {
            // field values
            String[] values = SPLIT_PATTERN.split(line);
            assertThat(values.length == headers.length, "invalid number of columns");

            BuoyObservation md = new BuoyObservation();

            // convert from utc clock time to epoch offset
            md.setTime(ConversionUtil.utcCalendarToEpochMillis(
                    findRequiredInt(values, posYear),
                    findRequiredInt(values, posMonth),
                    findRequiredInt(values, posDay),
                    findRequiredInt(values, posHour),
                    findRequiredInt(values, posMin)));

            // no conversion needed...
            md.setWindDirection(findInt(values, posWindDir));
            md.setWaveDirection(findInt(values, posWaveDir));
            md.setDominantPeriod(findDouble(values, posDomPer));
            md.setAveragePeriod(findDouble(values, posAvePer));

            // conversion needed...
            Double windSpd = findDouble(values, posWindSpd);
            if(windSpd != null) {
                md.setWindSpeed(ConversionUtil.mpsToKnots(windSpd));
            }

            Double gustSpd = findDouble(values, posGustSpd);
            if(gustSpd != null) {
                md.setWindGustSpeed(ConversionUtil.mpsToKnots(gustSpd));
            }

            Double waveHt = findDouble(values, posWaveHt);
            if(waveHt != null) {
                md.setWaveHeight(ConversionUtil.metersToFeet(waveHt));
            }

            Double airTemp = findDouble(values, posAirTemp);
            if(airTemp != null) {
                md.setAirTemperature(ConversionUtil.celsiusToFahrenheit(airTemp));
            }

            Double waterTemp = findDouble(values, posWaterTemp);
            if(waterTemp != null) {
                md.setWaterTemperature(ConversionUtil.celsiusToFahrenheit(waterTemp));
            }

            list.add(md);
        }

        return list;
    }

    private static int findRequiredInt(String[] columns, int index) throws IOException {
        Integer val = findInt(columns, index);
        assertThat(val != null, "required column missing: " + index);
        return val;
    }

    private static Double findDouble(String[] columns, Integer index) {
        String val = find(columns, index);
        return val == null ? null : Double.parseDouble(val);
    }

    private static Integer findInt(String[] columns, Integer index) {
        String val = find(columns, index);
        return val == null ? null : Integer.parseInt(val);
    }

    private static String find(String[] columns, Integer index) {
        String column = index == null ? null : columns[index];
        return column == null || column.equals(UNKNOWN) ? null : column;
    }

    private static int findRequired(String[] allHeaders, String ... targets) throws IOException {
        Integer index = find(allHeaders, targets);
        assertThat(index != null, "required header missing: " + targets[0]);
        return index;
    }

    private static Integer find(String[] allHeaders, String ... targets) throws IOException {
        for (int i=0; i<allHeaders.length; i++) {
            for (String target : targets) {
                if(target.equals(allHeaders[i])) {
                    return i;
                }
            }
        }

        return null;
    }

    private static void assertThat(boolean condition, String message) throws IOException {
        if(!condition) {
            throw new IOException(message);
        }
    }

}
