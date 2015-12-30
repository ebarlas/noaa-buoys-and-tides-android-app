package barlas.noaa.tide.client.http;

import junit.framework.Assert;
import junit.framework.TestCase;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;

import barlas.noaa.tide.Tide;

public class TideParserTest extends TestCase {

    public void testMalformed() throws IOException {
        try {
            parse("junk!");
            Assert.fail("i/o exception expected");
        } catch (IOException e) {
            // expected
        }
    }

    public void testComplete() throws IOException {
        String text = "station_id:METAVAR:TEXT:61\tsensor_id:METAVAR:TEXT:61\tlatitude [degree]\tlongitude [degree]\ttime_ISO8601\tsea_surface_height_amplitude_due_to_equilibrium_ocean_tide [feet]\ttype\tdatum_id\tvertical_position [feet]\n" +
                "urn:ioos:station:NOAA.NOS.CO-OPS:9414290\turn:ioos:sensor:NOAA.NOS.CO-OPS:9414290:PREDICTIONS\t37.8067\t-122.4650\t2015-12-28T10:05:00Z\t5.262\tH\turn:ioos:def:datum:noaa::MLLW\t5.976\n" +
                "urn:ioos:station:NOAA.NOS.CO-OPS:9414290\turn:ioos:sensor:NOAA.NOS.CO-OPS:9414290:PREDICTIONS\t37.8067\t-122.4650\t2015-12-28T15:00:00Z\t2.580\tL\turn:ioos:def:datum:noaa::MLLW\t5.976\n" +
                "urn:ioos:station:NOAA.NOS.CO-OPS:9414290\turn:ioos:sensor:NOAA.NOS.CO-OPS:9414290:PREDICTIONS\t37.8067\t-122.4650\t2015-12-28T20:50:00Z\t5.802\tH\turn:ioos:def:datum:noaa::MLLW\t5.976";

        List<Tide> tides = parse(text);
        Assert.assertEquals(3, tides.size());
        Assert.assertEquals(5.262, tides.get(0).getLevel());
        Assert.assertTrue(tides.get(0).isHigh());
        Assert.assertEquals(2.580, tides.get(1).getLevel());
        Assert.assertFalse(tides.get(1).isHigh());
        Assert.assertEquals(5.802, tides.get(2).getLevel());
        Assert.assertTrue(tides.get(2).isHigh());
    }

    public void testIncomplete() throws IOException {
        String text = "station_id:METAVAR:TEXT:61\tsensor_id:METAVAR:TEXT:61\tlatitude [degree]\tlongitude [degree]\ttime_ISO8601\tsea_surface_height_amplitude_due_to_equilibrium_ocean_tide [feet]\ttype\tdatum_id\tvertical_position [feet]\n" +
                "urn:ioos:station:NOAA.NOS.CO-OPS:9414290\turn:ioos:sensor:NOAA.NOS.CO-OPS:9414290:PREDICTIONS\t37.8067\t-122.4650\t2015-12-28T10:05:00Z\t5.262\tH\turn:ioos:def:datum:noaa::MLLW\t5.976\n" +
                "urn:ioos:station:NOAA.NOS.CO-OPS:9414290\turn:ioos:sensor:NOAA.NOS.CO-OPS:9414290:PREDICTIONS\t37.8067\t-122.4650\t2015-12-28T15:00:00Z\t2.580\tL\turn:ioos:def:datum:noaa::MLLW\t5.976\n" +
                "urn:ioos:station:NOAA.NOS.CO-OPS:9414290\turn:ioos:sensor:NOAA.NOS.CO-OPS:9414290:PREDICTIONS\t37.8067\t-122.4650\t2015-12-28T20:50:00Z\t5.802\tH\turn:ioos:def:datum:noaa::MLLW";

        try {
            parse(text);
            Assert.fail("i/o exception expected");
        } catch (IOException e) {
            // expected
        }
    }

    private static List<Tide> parse(String input) throws IOException {
        return TideParser.parse(new ByteArrayInputStream(input.getBytes()));
    }

}
