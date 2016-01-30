package barlas.noaa.tide.db.sql;

import android.test.AndroidTestCase;

import junit.framework.Assert;

import java.util.Arrays;
import java.util.List;

import barlas.noaa.tide.Tide;
import barlas.noaa.tide.TideStation;
import barlas.noaa.tide.TideStations;
import barlas.noaa.tide.db.TideConfiguration;

public class SqlTideDbTest extends AndroidTestCase {

    private TideStation station;
    private SqlTideDb db;

    @Override
    protected void setUp() throws Exception {
        station = TideStations.getTideStations().get(0);
        db = new SqlTideDb(new SqlTideDbHelper(getContext()));
    }

    public void testObservations() throws Exception {
        long now = System.currentTimeMillis();
        long previousTime = now - 1;
        long nextTime = now + 1;

        Tide[] tides = {new Tide(previousTime, 10.0, true), new Tide(nextTime, 5, false)};

        db.setTides(station.getId(), Arrays.asList(tides));

        List<Tide> results = db.getTides(station.getId(), previousTime, nextTime);
        Assert.assertEquals(2, results.size());
        Assert.assertEquals(nextTime, results.get(0).getTime());
        Assert.assertEquals(5.0, results.get(0).getLevel());
        Assert.assertFalse(results.get(0).isHigh());
        Assert.assertEquals(previousTime, results.get(1).getTime());
        Assert.assertEquals(10.0, results.get(1).getLevel());
        Assert.assertTrue(results.get(1).isHigh());

        Tide t = db.getNextTide(station.getId(), now);
        Assert.assertNotNull(t);
        Assert.assertEquals(nextTime, t.getTime());

        t = db.getLastTide(station.getId());
        Assert.assertNotNull(t);
        Assert.assertEquals(nextTime, t.getTime());
    }

    public void testConfigurations() {
        List<TideConfiguration> configurations = db.getConfigurations();
        Assert.assertEquals(station.getId(), configurations.get(0).getId());

        TideConfiguration configuration = db.getConfiguration(station.getId());
        Assert.assertNotNull(configuration);
        Assert.assertEquals(station.getId(), configuration.getId());

        TideConfiguration update = new TideConfiguration(station.getId(), true, true, true);
        db.updateConfiguration(update);
        configuration = db.getConfiguration(station.getId());
        Assert.assertTrue(configuration.isEnabled());
        Assert.assertTrue(configuration.isAlertHigh());
        Assert.assertTrue(configuration.isAlertLow());

        update = new TideConfiguration(station.getId(), false, false, false);
        db.updateConfiguration(update);
        configuration = db.getConfiguration(station.getId());
        Assert.assertFalse(configuration.isEnabled());
        Assert.assertFalse(configuration.isAlertHigh());
        Assert.assertFalse(configuration.isAlertLow());
    }

}
