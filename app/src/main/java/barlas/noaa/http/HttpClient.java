package barlas.noaa.http;

import android.support.annotation.NonNull;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class HttpClient {

    private static final int TIMEOUT_CONNECT = 15000;
    private static final int TIMEOUT_READ = 30000;
    private static final String METHOD_GET = "GET";

    @NonNull
    public static InputStream openStream(@NonNull String url) throws IOException {
        // make request
        URL u = new URL(url);
        HttpURLConnection connection = (HttpURLConnection) u.openConnection();
        connection.setConnectTimeout(TIMEOUT_CONNECT);
        connection.setReadTimeout(TIMEOUT_READ);
        connection.setRequestMethod(METHOD_GET);

        // verify status
        int responseCode = connection.getResponseCode();
        assertThat(responseCode >= 200 && responseCode < 300, "unexpected status code: " + responseCode);

        return connection.getInputStream();
    }

    public static void assertThat(boolean condition, @NonNull String message) throws IOException {
        if(!condition) {
            throw new IOException(message);
        }
    }

}
