package barlas.noaa.buoy;

import junit.framework.Assert;
import junit.framework.TestCase;

import java.util.Arrays;

import barlas.noaa.buoy.BuoyFunction;

public class BuoyFunctionTest extends TestCase {

    public void testAverage() {
        Assert.assertEquals(2.0, BuoyFunction.AVERAGE.evaluate(Arrays.asList(1.0, 2.0, 3.0)));
    }

    public void testMax() {
        Assert.assertEquals(3.0, BuoyFunction.MAX.evaluate(Arrays.asList(1.0, 2.0, 3.0)));
    }

    public void testMin() {
        Assert.assertEquals(1.0, BuoyFunction.MIN.evaluate(Arrays.asList(1.0, 2.0, 3.0)));
    }


}
