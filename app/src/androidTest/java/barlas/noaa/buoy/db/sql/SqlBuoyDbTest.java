package barlas.noaa.buoy.db.sql;

import android.test.AndroidTestCase;

import junit.framework.Assert;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyConfiguration;
import barlas.noaa.buoy.BuoyExpression;
import barlas.noaa.buoy.BuoyFunction;
import barlas.noaa.buoy.BuoyFunctionOperand;
import barlas.noaa.buoy.BuoyLiteralOperand;
import barlas.noaa.buoy.BuoyMetric;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.BuoyOperator;
import barlas.noaa.buoy.BuoyRule;
import barlas.noaa.buoy.Buoys;
import barlas.noaa.buoy.db.DuplicateRuleNameException;
import barlas.noaa.buoy.db.InvalidRuleIdException;

public class SqlBuoyDbTest extends AndroidTestCase {

    private Buoy buoy;
    private Buoy extraBuoy;
    private SqlBuoyDb db;

    @Override
    protected void setUp() throws Exception {
        buoy = Buoys.getBuoys().get(0);
        extraBuoy = Buoys.getBuoys().get(1);
        db = new SqlBuoyDb(new SqlBuoyDbHelper(getContext()));
    }

    public void testObservations() throws Exception {
        long now = System.currentTimeMillis();

        BuoyObservation[] observations = {newBuoyObservation(now - 1, 11.0), newBuoyObservation(now, 10.0)};

        db.setObservations(buoy.getId(), Arrays.asList(observations));

        BuoyObservation obs = db.getObservation(buoy.getId());
        Assert.assertNotNull(obs);
        Assert.assertEquals(observations[1].getTime(), obs.getTime());
        Assert.assertEquals(observations[1].getWaveHeight(), obs.getWaveHeight());

        List<BuoyObservation> list = db.getObservations(buoy.getId(), 2);
        Assert.assertEquals(2, list.size());
        Assert.assertEquals(observations[1].getTime(), list.get(0).getTime());
        Assert.assertEquals(observations[0].getTime(), list.get(1).getTime());

        list = db.getObservations(buoy.getId(), now - 1);
        Assert.assertEquals(1, list.size());
        Assert.assertEquals(observations[1].getTime(), list.get(0).getTime());

        list = db.getObservations(buoy.getId(), now - 2);
        Assert.assertEquals(2, list.size());
        Assert.assertEquals(observations[1].getTime(), list.get(0).getTime());
        Assert.assertEquals(observations[0].getTime(), list.get(1).getTime());
    }

    public void testMultipleObservations() throws Exception {
        long now = System.currentTimeMillis();

        BuoyObservation[] observations = {newBuoyObservation(now - 1, 11.0), newBuoyObservation(now, 10.0)};
        BuoyObservation[] extraObservations = {newBuoyObservation(now - 1, 7.0), newBuoyObservation(now, 5.0)};

        db.updateConfiguration(new BuoyConfiguration(buoy.getId(), true));
        db.updateConfiguration(new BuoyConfiguration(extraBuoy.getId(), true));

        db.setObservations(buoy.getId(), Arrays.asList(observations));
        db.setObservations(extraBuoy.getId(), Arrays.asList(extraObservations));

        Map<String, BuoyObservation> map = db.getObservations(true);
        Assert.assertEquals(2, map.size());
        Assert.assertEquals(now, map.get(buoy.getId()).getTime());
        Assert.assertEquals(now, map.get(extraBuoy.getId()).getTime());

        db.updateConfiguration(new BuoyConfiguration(extraBuoy.getId(), false));
        map = db.getObservations(true);
        Assert.assertEquals(1, map.size());
        Assert.assertEquals(now, map.get(buoy.getId()).getTime());
    }

    public void testConfigurations() {
        List<BuoyConfiguration> configurations = db.getConfigurations();
        Assert.assertEquals(buoy.getId(), configurations.get(0).getId());

        BuoyConfiguration configuration = db.getConfiguration(buoy.getId());
        Assert.assertNotNull(configuration);
        Assert.assertEquals(buoy.getId(), configuration.getId());

        BuoyConfiguration update = new BuoyConfiguration(buoy.getId(), true);
        db.updateConfiguration(update);
        configuration = db.getConfiguration(buoy.getId());
        Assert.assertTrue(configuration.isEnabled());

        update = new BuoyConfiguration(buoy.getId(), false);
        db.updateConfiguration(update);
        configuration = db.getConfiguration(buoy.getId());
        Assert.assertFalse(configuration.isEnabled());
    }

    public void testRules() {
        db.deleteRules();

        String name = "test";
        long ruleId = db.createRule(name);
        BuoyRule rule = db.getRule(ruleId);
        Assert.assertNotNull(rule);
        Assert.assertEquals(name, rule.getName());
        Assert.assertTrue(rule.isEnabled());
        Assert.assertTrue(rule.getExpressions().isEmpty());
        Assert.assertTrue(rule.getBuoyIds().isEmpty());

        db.updateRule(ruleId, false);
        db.updateRule(ruleId, Collections.singleton(buoy.getId()));
        rule = db.getRule(ruleId);
        Assert.assertFalse(rule.isEnabled());
        Assert.assertEquals(Collections.singleton(buoy.getId()), rule.getBuoyIds());

        BuoyExpression expression = new BuoyExpression(
                BuoyOperator.GREATER_THAN,
                new BuoyFunctionOperand(BuoyMetric.WAVE_HEIGHT, BuoyFunction.AVERAGE, 3, 0),
                new BuoyLiteralOperand(5.0));
        db.updateRule(ruleId, Collections.singletonList(expression));
        rule = db.getRule(ruleId);
        Assert.assertEquals(Collections.singletonList(expression), rule.getExpressions());

        Map<Long, BuoyRule> rules = db.getRules();
        Assert.assertEquals(1, rules.size());
        Assert.assertFalse(rules.get(ruleId).isEnabled());
        Assert.assertEquals(Collections.singleton(buoy.getId()), rules.get(ruleId).getBuoyIds());
        Assert.assertEquals(Collections.singletonList(expression), rules.get(ruleId).getExpressions());

        try {
            db.createRule(name);
            Assert.fail("expected DuplicateRuleNameException");
        } catch (DuplicateRuleNameException ignore) {}

        db.deleteRule(ruleId);

        try {
            db.deleteRule(ruleId);
            Assert.fail("expected InvalidRuleIdException");
        } catch (InvalidRuleIdException ignore) {}

        try {
            db.updateRule(ruleId, false);
            Assert.fail("expected InvalidRuleIdException");
        } catch (InvalidRuleIdException ignore) {}

        try {
            db.updateRule(ruleId, Collections.singleton(buoy.getId()));
            Assert.fail("expected InvalidRuleIdException");
        } catch (InvalidRuleIdException ignore) {}

        try {
            db.updateRule(ruleId, Collections.singletonList(expression));
            Assert.fail("expected InvalidRuleIdException");
        } catch (InvalidRuleIdException ignore) {}
    }

    private static BuoyObservation newBuoyObservation(long time, double waveHeight) {
        BuoyObservation obs = new BuoyObservation();
        obs.setTime(time);
        obs.setWaveHeight(waveHeight);
        return obs;
    }

}
