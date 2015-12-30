package barlas.noaa.buoy;

import junit.framework.Assert;
import junit.framework.TestCase;

import java.util.List;

import barlas.noaa.geolocation.GeoLocation;

public class BuoysTest extends TestCase {

    public void testGetBuoys() {
        List<Buoy> buoys = Buoys.getBuoys();
        Assert.assertEquals(2, buoys.size());
        Assert.assertEquals("46013", buoys.get(0).getId());
        Assert.assertEquals("46214", buoys.get(1).getId());
    }

    public void testGetBuoysOrderByDistance() {
        List<Buoy> buoys = Buoys.getBuoysOrderByDistance(new GeoLocation(37.946, -123.469));
        Assert.assertEquals(2, buoys.size());
        Assert.assertEquals("46214", buoys.get(0).getId());
        Assert.assertEquals("46013", buoys.get(1).getId());
    }

    public void testGetBuoysInRange() {
        List<Buoy> buoys = Buoys.getBuoysInRange(new GeoLocation(37.946, -123.469), 1);
        Assert.assertEquals(1, buoys.size());
        Assert.assertEquals("46214", buoys.get(0).getId());
    }

}
