package barlas.noaa.tide.client.http;

import android.support.annotation.NonNull;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import barlas.noaa.http.HttpClient;
import barlas.noaa.tide.Tide;
import barlas.noaa.units.ConversionUtil;

public class TideParser {

    private static final Pattern SPLIT_PATTERN = Pattern.compile("\t");

    private static final String TIME = "time_ISO8601";
    private static final String HEIGHT = "sea_surface_height_amplitude_due_to_equilibrium_ocean_tide [feet]";
    private static final String TYPE = "type";

    private static final String HIGH = "H";

    @NonNull
    public static List<Tide> parse(@NonNull InputStream inputStream) throws IOException {
        // buffered reader for line buffering
        BufferedReader in = new BufferedReader(new InputStreamReader(inputStream));

        // header positions
        String line = in.readLine();
        String[] headers = SPLIT_PATTERN.split(line);
        int timePos = findPosition(headers, TIME);
        int heightPos = findPosition(headers, HEIGHT);
        int typePos = findPosition(headers, TYPE);

        // organize tides into ordered list
        List<Tide> tides = new ArrayList<>();

        while((line = in.readLine()) != null) {
            String[] values = SPLIT_PATTERN.split(line);
            HttpClient.assertThat(values.length == headers.length, "incomplete data line");

            boolean high = values[typePos].equals(HIGH);
            long time = parseDateText(values[timePos]);
            double level = Double.parseDouble(values[heightPos]);

            tides.add(new Tide(time, level, high));
        }

        return tides;
    }

    private static long parseDateText(String text) throws IOException {
        try {
            return ConversionUtil.parseDateText(text);
        } catch(ParseException e) {
            throw new IOException(e);
        }
    }

    private static int findPosition(String[] values, String search) throws IOException {
        for(int i=0; i<values.length; i++) {
            if(values[i].equals(search)) {
                return i;
            }
        }

        throw new IOException("required header missing: " + search);
    }

}
