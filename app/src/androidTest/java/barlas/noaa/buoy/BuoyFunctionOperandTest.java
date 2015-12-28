package barlas.noaa.buoy;

import junit.framework.Assert;
import junit.framework.TestCase;

import java.util.Arrays;
import java.util.List;

import barlas.noaa.buoy.BuoyFunction;
import barlas.noaa.buoy.BuoyFunctionOperand;
import barlas.noaa.buoy.BuoyMetric;
import barlas.noaa.buoy.BuoyObservation;

public class BuoyFunctionOperandTest extends TestCase {

    public void testEvaluate() {
        List<BuoyObservation> observations = Arrays.asList(newBuoyObservation(10), newBuoyObservation(4), newBuoyObservation(8));
        Assert.assertEquals(10.0, new BuoyFunctionOperand(BuoyMetric.WAVE_HEIGHT, BuoyFunction.MAX, 1, 0).evaluate(observations));
        Assert.assertEquals(4.0, new BuoyFunctionOperand(BuoyMetric.WAVE_HEIGHT, BuoyFunction.MAX, 2, 1).evaluate(observations));
        Assert.assertEquals(6.0, new BuoyFunctionOperand(BuoyMetric.WAVE_HEIGHT, BuoyFunction.AVERAGE, 3, 1).evaluate(observations));
        Assert.assertEquals(4.0, new BuoyFunctionOperand(BuoyMetric.WAVE_HEIGHT, BuoyFunction.MIN, 3, 0).evaluate(observations));
    }

    public void testEvaluateWithPartialData() {
        List<BuoyObservation> observations = Arrays.asList(newBuoyObservation(10), new BuoyObservation(), newBuoyObservation(8));
        Assert.assertEquals(10.0, new BuoyFunctionOperand(BuoyMetric.WAVE_HEIGHT, BuoyFunction.MAX, 1, 0).evaluate(observations));
        Assert.assertNull(new BuoyFunctionOperand(BuoyMetric.WAVE_HEIGHT, BuoyFunction.MAX, 2, 1).evaluate(observations));
        Assert.assertEquals(8.0, new BuoyFunctionOperand(BuoyMetric.WAVE_HEIGHT, BuoyFunction.AVERAGE, 3, 1).evaluate(observations));
        Assert.assertEquals(8.0, new BuoyFunctionOperand(BuoyMetric.WAVE_HEIGHT, BuoyFunction.MIN, 3, 0).evaluate(observations));
        Assert.assertEquals(9.0, new BuoyFunctionOperand(BuoyMetric.WAVE_HEIGHT, BuoyFunction.AVERAGE, 3, 0).evaluate(observations));
    }

    private static BuoyObservation newBuoyObservation(double waveHeight) {
        BuoyObservation obs = new BuoyObservation();
        obs.setWaveHeight(waveHeight);
        return obs;
    }

}
