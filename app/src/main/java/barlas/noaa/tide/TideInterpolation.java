package barlas.noaa.tide;

import java.util.Arrays;

/**
 * Tide interpolation table based on predictions for the following period for San Francisco
 * tide station 9414290.
 *
 * Low tide of 1.855 ft @ 2016-02-15T06:07:00Z
 * High tide of 6.075 ft @ 2016-02-15T12:49:00Z
 *
 * Range = 4.22 ft
 * Duration = 402 minutes
 *
 * High/low tide API call:
 * http://opendap.co-ops.nos.noaa.gov/ioos-dif-sos/SOS?service=SOS&request=GetObservation&version=1.0.0&observedProperty=sea_surface_height_amplitude_due_to_equilibrium_ocean_tide&offering=urn:ioos:station:NOAA.NOS.CO-OPS:9414290&responseFormat=text%2Fcsv&eventTime=2016-02-15T00:00:00Z/2016-02-15T23:59:00Z&dataType=HighLowTidePredictions&unit=Feet
 *
 * 6-minute tide predictions:
 * http://opendap.co-ops.nos.noaa.gov/ioos-dif-sos/SOS?service=SOS&request=GetObservation&version=1.0.0&observedProperty=sea_surface_height_amplitude_due_to_equilibrium_ocean_tide&offering=urn:ioos:station:NOAA.NOS.CO-OPS:9414290&responseFormat=text%2Fcsv&eventTime=2016-02-15T00:00:00Z/2016-02-15T12:59:00Z&dataType=SixMinuteTidePredictions&unit=Feet
 */
public class TideInterpolation {

    private static final double[] TIMES = {
            0.0000, 0.0124, 0.0274, 0.0423, 0.0572,
            0.0721, 0.0871, 0.1020, 0.1169, 0.1318,
            0.1468, 0.1617, 0.1766, 0.1915, 0.2065,
            0.2214, 0.2363, 0.2512, 0.2662, 0.2811,
            0.2960, 0.3109, 0.3259, 0.3408, 0.3557,
            0.3706, 0.3856, 0.4005, 0.4154, 0.4303,
            0.4453, 0.4602, 0.4751, 0.4900, 0.5050,
            0.5199, 0.5348, 0.5498, 0.5647, 0.5796,
            0.5945, 0.6095, 0.6244, 0.6393, 0.6542,
            0.6692, 0.6841, 0.6990, 0.7139, 0.7289,
            0.7438, 0.7587, 0.7736, 0.7886, 0.8035,
            0.8184, 0.8333, 0.8483, 0.8632, 0.8781,
            0.8930, 0.9080, 0.9229, 0.9378, 0.9527,
            0.9677, 0.9826, 0.9975, 1.0000};

    private static final double[] LEVELS = {
            0.0000, 0.0002, 0.0017, 0.0043, 0.0078,
            0.0123, 0.0180, 0.0249, 0.0325, 0.0412,
            0.0509, 0.0616, 0.0732, 0.0855, 0.0988,
            0.1130, 0.1280, 0.1436, 0.1602, 0.1773,
            0.1950, 0.2133, 0.2322, 0.2517, 0.2718,
            0.2922, 0.3130, 0.3341, 0.3557, 0.3775,
            0.3998, 0.4220, 0.4445, 0.4671, 0.4898,
            0.5126, 0.5353, 0.5581, 0.5806, 0.6031,
            0.6256, 0.6476, 0.6694, 0.6910, 0.7123,
            0.7332, 0.7536, 0.7735, 0.7927, 0.8116,
            0.8296, 0.8472, 0.8640, 0.8801, 0.8953,
            0.9095, 0.9230, 0.9355, 0.9469, 0.9576,
            0.9668, 0.9751, 0.9825, 0.9884, 0.9931,
            0.9967, 0.9988, 0.9998, 1.0000};

    public static double level(double time) {
        if (time < 0 || time > 1) {
            throw new IllegalArgumentException("time must be between 0.0 and 1.0");
        }

        int index = Arrays.binarySearch(TIMES, time);
        return LEVELS[index >= 0 ? index : -(index + 1)];
    }

    public static double level(double prevTime, double nextTime, double testTime) {
        double timeRange = nextTime - prevTime;
        double timeOffset = testTime - prevTime;
        return level(timeOffset / timeRange);
    }

    public static double level(double prevTime, double nextTime, double testTime, double prevLevel, double nextLevel) {
        double timeRange = nextTime - prevTime;
        double timeOffset = testTime - prevTime;
        double timeFraction = timeOffset / timeRange;
        double levelRange = nextLevel - prevLevel;
        return prevLevel + levelRange * level(timeFraction);
    }

}
