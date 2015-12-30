package barlas.noaa.buoy.client.http;

import android.support.annotation.NonNull;

import java.io.IOException;
import java.util.List;

import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.client.BuoyClient;
import barlas.noaa.http.HttpClient;

public class HttpBuoyClient implements BuoyClient {

    /**
     * Sample: http://www.ndbc.noaa.gov/data/5day2/46013_5day.txt
     */
    private static final String FIVE_DAY_URL_FORMAT = "http://www.ndbc.noaa.gov/data/5day2/%s_5day.txt";

    /**
     * Sample: http://www.ndbc.noaa.gov/data/realtime2/46013.txt
     */
    private static final String FORTY_FIVE_DAY_URL_FORMAT = "http://www.ndbc.noaa.gov/data/realtime2/%s.txt";

    @Override
    public @NonNull List<BuoyObservation> getFiveDay(@NonNull String buoyId) throws IOException {
        return getMeteorologicalData(String.format(FIVE_DAY_URL_FORMAT, buoyId));
    }

    @Override
    public @NonNull List<BuoyObservation> getFortyFiveDay(@NonNull String buoyId) throws IOException {
        return getMeteorologicalData(String.format(FORTY_FIVE_DAY_URL_FORMAT, buoyId));
    }

    private static List<BuoyObservation> getMeteorologicalData(String url) throws IOException {
        return BuoyObservationParser.parse(HttpClient.openStream(url));
    }

}
