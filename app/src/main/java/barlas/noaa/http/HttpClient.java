package barlas.noaa.http;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;

public class HttpClient {

    private static final int TIMEOUT_CONNECT = 15000;
    private static final int TIMEOUT_READ = 30000;
    private static final String METHOD_GET = "GET";
    private static final String HEADER_IF_MODIFIED = "If-Modified-Since";
    private static final String HEADER_LAST_MODIFIED = "Last-Modified";

    @NonNull
    public static Response sendRequest(@NonNull String url) throws IOException {
        return sendRequest(url, null);
    }

    @NonNull
    public static Response sendRequest(@NonNull String url, @Nullable String lastModified) throws IOException {
        // make request
        URL u = new URL(url);
        HttpURLConnection connection = (HttpURLConnection) u.openConnection();
        connection.setConnectTimeout(TIMEOUT_CONNECT);
        connection.setReadTimeout(TIMEOUT_READ);
        connection.setRequestMethod(METHOD_GET);

        if (lastModified != null) {
            connection.setRequestProperty(HEADER_IF_MODIFIED, lastModified);
        }

        return new Response(
                connection.getResponseCode(),
                connection.getInputStream(),
                connection.getHeaderField(HEADER_LAST_MODIFIED));
    }

}
