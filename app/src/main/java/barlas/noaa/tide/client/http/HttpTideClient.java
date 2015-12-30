package barlas.noaa.tide.client.http;

import android.support.annotation.NonNull;

import java.io.IOException;
import java.util.List;

import barlas.noaa.http.HttpClient;
import barlas.noaa.tide.Tide;
import barlas.noaa.tide.client.TideClient;
import barlas.noaa.units.ConversionUtil;

public class HttpTideClient implements TideClient {

    private static final String STATION_ID = "{stationId}";
    private static final String BEGIN_RANGE = "{beginRange}";
    private static final String END_RANGE = "{endRange}";

    private static final String URL_FORMAT = "http://opendap.co-ops.nos.noaa.gov/ioos-dif-sos/SOS" +
            "?service=SOS" +
            "&request=GetObservation" +
            "&version=1.0.0" +
            "&observedProperty=sea_surface_height_amplitude_due_to_equilibrium_ocean_tide" +
            "&offering=urn:ioos:station:NOAA.NOS.CO-OPS:{stationId}" +
            "&responseFormat=text%2Ftab-separated-values" +
            "&eventTime={beginRange}/{endRange}" +
            "&result=VerticalDatum%3D%3Durn:ioos:def:datum:noaa::MLLW" +
            "&dataType=HighLowTidePredictions" +
            "&unit=Feet";

    @NonNull
    @Override
    public List<Tide> query(@NonNull String stationId, long from, long to) throws IOException {
        String urlText = URL_FORMAT
                .replace(STATION_ID, stationId)
                .replace(BEGIN_RANGE, ConversionUtil.getDateText(from))
                .replace(END_RANGE, ConversionUtil.getDateText(to));

        return TideParser.parse(HttpClient.openStream(urlText));
    }

}
