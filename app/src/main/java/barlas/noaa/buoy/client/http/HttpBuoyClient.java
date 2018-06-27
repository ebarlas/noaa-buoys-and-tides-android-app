package barlas.noaa.buoy.client.http;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.client.BuoyClient;
import barlas.noaa.http.HttpClient;
import barlas.noaa.http.Modified;
import barlas.noaa.http.Response;

public class HttpBuoyClient implements BuoyClient {

    /**
     * Sample: https://www.ndbc.noaa.gov/data/5day2/46013_5day.txt
     */
    private static final String FIVE_DAY_URL_FORMAT = "https://www.ndbc.noaa.gov/data/5day2/%s_5day.txt";

    /**
     * Sample: https://www.ndbc.noaa.gov/data/realtime2/46013.txt
     */
    private static final String FORTY_FIVE_DAY_URL_FORMAT = "https://www.ndbc.noaa.gov/data/realtime2/%s.txt";

    @Override
    public @NonNull List<BuoyObservation> getFiveDay(@NonNull String buoyId) throws IOException {
        return getMeteorologicalData(String.format(FIVE_DAY_URL_FORMAT, buoyId));
    }

    @Override
    public @NonNull List<BuoyObservation> getFortyFiveDay(@NonNull String buoyId) throws IOException {
        return getMeteorologicalData(String.format(FORTY_FIVE_DAY_URL_FORMAT, buoyId));
    }

    @Nullable
    @Override
    public Modified<List<BuoyObservation>> getFortyFiveDayIfModified(@NonNull String buoyId, @Nullable String lastModified) throws IOException {
        Response response = HttpClient.sendRequest(String.format(FORTY_FIVE_DAY_URL_FORMAT, buoyId), lastModified);

        if (lastModified != null && response.getStatusCode() == 304) {
            return null;
        }

        if (response.getStatusCode() != 200) {
            throw new IOException("unexpected status code: " + response.getStatusCode());
        }

        InputStream inputStream = response.getInputStream();
        if (inputStream == null) {
            throw new IOException("null response input stream");
        }

        return new Modified<>(response.getLastModified(), BuoyObservationParser.parse(inputStream));
    }

    private static List<BuoyObservation> getMeteorologicalData(String url) throws IOException {
        Response response = HttpClient.sendRequest(url);
        if (response.getStatusCode() != 200) {
            throw new IOException("unexpected status code: " + response.getStatusCode());
        }

        InputStream inputStream = response.getInputStream();
        if (inputStream == null) {
            throw new IOException("null response input stream");
        }

        return BuoyObservationParser.parse(inputStream);
    }

}
