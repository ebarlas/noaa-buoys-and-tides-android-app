package barlas.noaa.http;

public class Modified<T> {

    private final String lastModified;
    private final T value;

    public Modified(String lastModified, T value) {
        this.lastModified = lastModified;
        this.value = value;
    }

    public String getLastModified() {
        return lastModified;
    }

    public T getValue() {
        return value;
    }

}
