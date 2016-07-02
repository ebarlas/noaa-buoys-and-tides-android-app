package barlas.noaa.units;

import android.support.annotation.NonNull;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

public class ConversionUtil {

    private static final String FORMAT_MINUTES = "%,d minutes";
    private static final String FORMAT_HOURS = "%,d hours";
    private static final String FORMAT_HOURS_MINUTES = "%,d hours, %,d minutes";

    /**
     * For calendar to epoch time conversion
     */
    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");

    /**
     * 16 compass directions that cover 360 degrees.  Each direction corresponds to 22.5 degrees.
     */
    private static final String[] DIRECTIONS = {"N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW", "N"};

    /**
     * 16 degree ranges that correspond to 16 compass directions above.  Each range covers 22.5 degrees.
     */
    private static final double[] DEGREES = {0, 11.25, 33.75, 56.25, 78.75, 101.25, 123.75, 146.25, 168.75, 191.25, 213.75, 236.25, 258.75, 281.25, 303.75, 326.25, 348.75};

    /**
     * Multiple for converting meters to feet
     */
    private static final double FEET_PER_METER = 3.28084;

    /**
     * Multiple for converting meters-per-second to knots (nautical mile)
     */
    private static final double KNOTS_PER_MPS = 1.94384;

    /**
     * Multiple for converting miles to knots (nautical mile)
     */
    private static final double KNOTS_PER_MILE = 0.868976;

    /**
     * UTC {@link SimpleDateFormat}.
     */
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.ENGLISH);

    static {
        DATE_FORMAT.setTimeZone(UTC);
    }

    public static double metersToFeet(double meters) {
        return meters * FEET_PER_METER;
    }

    public static double celsiusToFahrenheit(double celsius) {
        return (9 * celsius) / 5 + 32;
    }

    public static double mpsToKnots(double mps) {
        return mps * KNOTS_PER_MPS;
    }

    public static double mphToKnots(double mph) {
        return mph * KNOTS_PER_MILE;
    }

    public static String toDirection(double degrees) {
        int index = Arrays.binarySearch(DEGREES, degrees);
        return index >= 0 ? DIRECTIONS[index] : DIRECTIONS[-(index + 2)];
    }

    public static long utcCalendarToEpochMillis(int year, int month /* 1-based index */, int day, int hour, int minute) {
        GregorianCalendar calendar = new GregorianCalendar(year,
                month - 1, // 0-based month index
                day,
                hour,
                minute);

        calendar.setTimeZone(UTC);

        return calendar.getTime().getTime();
    }

    public static double distance(double lat1, double lon1, double lat2, double lon2) {
        double R = 3959; // mi
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        lat1 = Math.toRadians(lat1);
        lat2 = Math.toRadians(lat2);

        double a = Math.sin(dLat/2) * Math.sin(dLat/2) + Math.sin(dLon/2) * Math.sin(dLon/2) * Math.cos(lat1) * Math.cos(lat2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
        return R * c;
    }

    public synchronized static long parseDateText(@NonNull String text) throws ParseException {
        return DATE_FORMAT.parse(text).getTime();
    }

    public synchronized static String getDateText(long time) {
        return DATE_FORMAT.format(new Date(time));
    }

    public static String formatTimeAsHoursAndMinutes(long millis) {
        int minutes = (int) TimeUnit.MILLISECONDS.toMinutes(millis);
        int hours = (int) TimeUnit.MILLISECONDS.toHours(millis);
        minutes -= hours * TimeUnit.HOURS.toMinutes(1);

        if (hours == 0) {
            return String.format(FORMAT_MINUTES, minutes);
        }

        if (minutes == 0) {
            return String.format(FORMAT_HOURS, hours);
        }

        return String.format(FORMAT_HOURS_MINUTES, hours, minutes);
    }

}
