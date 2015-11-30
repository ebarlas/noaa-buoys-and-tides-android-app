package barlas.noaa.buoy.repository.memory;

import junit.framework.Assert;
import junit.framework.TestCase;

import java.util.List;

import barlas.noaa.buoy.Buoy;

public class InMemoryBuoyRepositoryTest extends TestCase {

    InMemoryBuoyRepository repository;

    @Override
    protected void setUp() throws Exception {
        repository = new InMemoryBuoyRepository(new Buoy[] {
                new Buoy("46013", "Bodega Bay", 38.242, -123.301),
                new Buoy("46214", "Point Reyes", 37.946, -123.469)});
    }

    public void testGetBuoys() {
        List<Buoy> buoys = repository.getBuoys();
        Assert.assertEquals(2, buoys.size());
        Assert.assertEquals("46013", buoys.get(0).getId());
        Assert.assertEquals("46214", buoys.get(1).getId());
    }

    public void testGetBuoysOrderByDistance() {
        List<Buoy> buoys = repository.getBuoysOrderByDistance(37.946, -123.469);
        Assert.assertEquals(2, buoys.size());
        Assert.assertEquals("46214", buoys.get(0).getId());
        Assert.assertEquals("46013", buoys.get(1).getId());
    }

    public void testGetBuoysInRange() {
        List<Buoy> buoys = repository.getBuoysInRange(37.946, -123.469, 1);
        Assert.assertEquals(1, buoys.size());
        Assert.assertEquals("46214", buoys.get(0).getId());
    }

}
