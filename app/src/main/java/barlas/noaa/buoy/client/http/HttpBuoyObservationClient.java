package barlas.noaa.buoy.client.http;

import android.support.annotation.NonNull;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;

import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.client.BuoyObservationClient;

public class HttpBuoyObservationClient implements BuoyObservationClient {

    /**
     * Sample: http://www.ndbc.noaa.gov/data/5day2/46013_5day.txt
     */
    private static final String FIVE_DAY_URL_FORMAT = "http://www.ndbc.noaa.gov/data/5day2/%s_5day.txt";

    /**
     * Sample: http://www.ndbc.noaa.gov/data/realtime2/46013.txt
     */
    private static final String FORTY_FIVE_DAY_URL_FORMAT = "http://www.ndbc.noaa.gov/data/realtime2/%s.txt";

    private static int TIMEOUT_CONNECT = 15000;
    private static int TIMEOUT_READ = 30000;
    private static String METHOD_GET = "GET";

    @Override
    public @NonNull List<BuoyObservation> getFiveDay(@NonNull Buoy buoy) throws IOException {
        return getMeteorologicalData(String.format(FIVE_DAY_URL_FORMAT, buoy.getId()));
    }

    @Override
    public @NonNull List<BuoyObservation> getFortyFiveDay(@NonNull Buoy buoy) throws IOException {
        return getMeteorologicalData(String.format(FORTY_FIVE_DAY_URL_FORMAT, buoy.getId()));
    }

    private static List<BuoyObservation> getMeteorologicalData(String url) throws IOException {
        // make request
        URL u = new URL(url);
        HttpURLConnection connection = (HttpURLConnection) u.openConnection();
        connection.setConnectTimeout(TIMEOUT_CONNECT);
        connection.setReadTimeout(TIMEOUT_READ);
        connection.setRequestMethod(METHOD_GET);

        // verify status
        int responseCode = connection.getResponseCode();
        assertThat(responseCode >= 200 && responseCode < 300, "unexpected status code: " + responseCode);

        return BuoyObservationParser.parse(connection.getInputStream());
    }

    private static void assertThat(boolean condition, String message) throws IOException {
        if(!condition) {
            throw new IOException(message);
        }
    }

}
