package barlas.noaa.buoy.client.http;

import junit.framework.Assert;
import junit.framework.TestCase;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;

import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.units.ConversionUtil;

public class BuoyObservationParserTest extends TestCase {

    public void testMalformed() throws IOException {
        try {
            parse("junk!");
            Assert.fail("i/o exception expected");
        } catch (IOException e) {
            // expected
        }
    }

    public void testComplete() throws IOException {
        String input = "#YY  MM DD hh mm WDIR WSPD GST  WVHT   DPD   APD MWD   PRES  ATMP  WTMP  DEWP  VIS PTDY  TIDE\n" +
                "#yr  mo dy hr mn degT m/s  m/s     m   sec   sec degT   hPa  degC  degC  degC  nmi  hPa    ft\n" +
                "2015 11 30 00 50 140  3.0  4.0   2.1    19  11.8  MM 1021.2  11.9  12.0    MM   MM +0.0    MM";

        List<BuoyObservation> bos = parse(input);
        Assert.assertEquals(1, bos.size());

        BuoyObservation obs = bos.get(0);
        Assert.assertEquals(ConversionUtil.utcCalendarToEpochMillis(2015, 11, 30, 0, 50), obs.getTime());
        Assert.assertEquals(Integer.valueOf(140), obs.getWindDirection());
        Assert.assertEquals(ConversionUtil.mpsToKnots(3.0), obs.getWindSpeed());
        Assert.assertEquals(ConversionUtil.mpsToKnots(4.0), obs.getWindGustSpeed());
        Assert.assertEquals(ConversionUtil.metersToFeet(2.1), obs.getWaveHeight());
        Assert.assertEquals(19.0, obs.getDominantPeriod());
        Assert.assertEquals(11.8, obs.getAveragePeriod());
        Assert.assertNull(obs.getWaveDirection());
        Assert.assertEquals(ConversionUtil.celsiusToFahrenheit(11.9), obs.getAirTemperature());
        Assert.assertEquals(ConversionUtil.celsiusToFahrenheit(12.0), obs.getWaterTemperature());
    }

    public void testIncomplete() throws IOException {
        String input = "#YY  MM DD hh mm WDIR WSPD GST  WVHT   DPD   APD MWD   PRES  ATMP  WTMP  DEWP  VIS PTDY  TIDE\n" +
                "#yr  mo dy hr mn degT m/s  m/s     m   sec   sec degT   hPa  degC  degC  degC  nmi  hPa    ft\n" +
                "2015 11 30 00 50 MM  MM  MM   MM    19  11.8  MM MM  MM  MM    MM   MM MM    MM";

        List<BuoyObservation> bos = parse(input);
        Assert.assertEquals(1, bos.size());

        BuoyObservation obs = bos.get(0);
        Assert.assertEquals(ConversionUtil.utcCalendarToEpochMillis(2015, 11, 30, 0, 50), obs.getTime());
        Assert.assertNull(obs.getWindDirection());
        Assert.assertNull(obs.getWindSpeed());
        Assert.assertNull(obs.getWindGustSpeed());
        Assert.assertNull(obs.getWaveHeight());
        Assert.assertEquals(19.0, obs.getDominantPeriod());
        Assert.assertEquals(11.8, obs.getAveragePeriod());
        Assert.assertNull(obs.getWaveDirection());
        Assert.assertNull(obs.getAirTemperature());
        Assert.assertNull(obs.getWaterTemperature());
    }

    public void testVariation() throws IOException {
        String input = "YYYY MM DD hh mm  WD WSPD  GST  WVHT   DPD   APD MWD  BARO   ATMP  WTMP  DEWP  VIS PTDY  TIDE\n" +
                "2016 02 13 05 50 320 10.0 12.0   3.9    17    MM  MM 1023.3  11.9  12.9    MM   MM +0.7    MM";

        List<BuoyObservation> bos = parse(input);
        Assert.assertEquals(1, bos.size());

        BuoyObservation obs = bos.get(0);
        Assert.assertEquals(ConversionUtil.utcCalendarToEpochMillis(2016, 2, 13, 5, 50), obs.getTime());
    }

    private static List<BuoyObservation> parse(String input) throws IOException {
        return BuoyObservationParser.parse(new ByteArrayInputStream(input.getBytes()));
    }

}
