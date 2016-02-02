package barlas.noaa.http;

import android.support.annotation.Nullable;

import java.io.InputStream;

public class Response {

    private final int statusCode;
    @Nullable
    private final InputStream inputStream;
    @Nullable
    private final String lastModified;

    public Response(int statusCode, @Nullable InputStream inputStream, @Nullable String lastModified) {
        this.statusCode = statusCode;
        this.inputStream = inputStream;
        this.lastModified = lastModified;
    }

    public int getStatusCode() {
        return statusCode;
    }

    @Nullable
    public InputStream getInputStream() {
        return inputStream;
    }

    @Nullable
    public String getLastModified() {
        return lastModified;
    }
}
