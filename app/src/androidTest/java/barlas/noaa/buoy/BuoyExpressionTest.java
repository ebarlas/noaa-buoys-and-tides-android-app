package barlas.noaa.buoy;

import junit.framework.Assert;
import junit.framework.TestCase;

import java.util.Arrays;
import java.util.List;

import barlas.noaa.buoy.BuoyExpression;
import barlas.noaa.buoy.BuoyFunction;
import barlas.noaa.buoy.BuoyFunctionOperand;
import barlas.noaa.buoy.BuoyLiteralOperand;
import barlas.noaa.buoy.BuoyMetric;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.BuoyOperator;

public class BuoyExpressionTest extends TestCase {

    private static final List<BuoyObservation> observations = Arrays.asList(
            newBuoyObservation(10),
            newBuoyObservation(4),
            newBuoyObservation(8));

    public void testBuoyExpressions() {
        Assert.assertTrue(new BuoyExpression(
                BuoyOperator.GREATER_THAN,
                new BuoyFunctionOperand(BuoyMetric.WAVE_HEIGHT, BuoyFunction.AVERAGE, 3, 0),
                new BuoyLiteralOperand(5.0)).evaluate(observations));
        Assert.assertTrue(new BuoyExpression(
                BuoyOperator.EQUALS,
                new BuoyFunctionOperand(BuoyMetric.WAVE_HEIGHT, BuoyFunction.MAX, 3, 0),
                new BuoyLiteralOperand(10.0)).evaluate(observations));
        Assert.assertTrue(new BuoyExpression(
                BuoyOperator.EQUALS,
                new BuoyLiteralOperand(10.0),
                new BuoyLiteralOperand(10.0)).evaluate(observations));
        Assert.assertTrue(new BuoyExpression(
                BuoyOperator.LESS_THAN_EQUALS,
                new BuoyLiteralOperand(10.0),
                new BuoyLiteralOperand(10.0)).evaluate(observations));
        Assert.assertTrue(new BuoyExpression(
                BuoyOperator.GREATER_THAN,
                new BuoyFunctionOperand(BuoyMetric.WAVE_HEIGHT, BuoyFunction.MAX, 1, 0),
                new BuoyFunctionOperand(BuoyMetric.WAVE_HEIGHT, BuoyFunction.AVERAGE, 3, 1)).evaluate(observations));
    }

    public void testExpressionsWithInsufficientData() {
        Assert.assertFalse(new BuoyExpression(
                BuoyOperator.GREATER_THAN,
                new BuoyFunctionOperand(BuoyMetric.WIND_SPEED, BuoyFunction.AVERAGE, 3, 0),
                new BuoyLiteralOperand(5.0)).evaluate(observations));
    }

    private static BuoyObservation newBuoyObservation(double waveHeight) {
        BuoyObservation obs = new BuoyObservation();
        obs.setWaveHeight(waveHeight);
        return obs;
    }

}
