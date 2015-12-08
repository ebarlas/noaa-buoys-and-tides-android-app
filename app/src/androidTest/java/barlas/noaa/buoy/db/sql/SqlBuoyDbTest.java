package barlas.noaa.buoy.db.sql;

import android.support.annotation.NonNull;
import android.test.AndroidTestCase;

import junit.framework.Assert;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.SynchronousQueue;

import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyCallback;
import barlas.noaa.buoy.BuoyObservation;

public class SqlBuoyDbTest extends AndroidTestCase {

    public void testSqlBuoyDb() throws Exception {
        SqlBuoyDbHelper helper = new SqlBuoyDbHelper(getContext());
        SqlBuoyDb db = new SqlBuoyDb(helper);

        long now = System.currentTimeMillis();

        Buoy buoy = new Buoy("46013", "Bodega Bay", 38.242, -123.301);
        BuoyObservation[] observations = {newBuoyObservation(now - 1, 11.0), newBuoyObservation(now, 10.0)};

        db.set(buoy, Arrays.asList(observations));

        BuoyObservation obs = db.getMostRecent(buoy);
        Assert.assertNotNull(obs);
        Assert.assertEquals(observations[1].getTime(), obs.getTime());
        Assert.assertEquals(observations[1].getWaveHeight(), obs.getWaveHeight());

        List<BuoyObservation> list = db.getMostRecent(buoy, 2);
        Assert.assertEquals(2, list.size());
        Assert.assertEquals(observations[1].getTime(), list.get(0).getTime());
        Assert.assertEquals(observations[0].getTime(), list.get(1).getTime());

        list = db.getSince(buoy, now - 1);
        Assert.assertEquals(1, list.size());
        Assert.assertEquals(observations[1].getTime(), list.get(0).getTime());

        list = db.getSince(buoy, now - 2);
        Assert.assertEquals(2, list.size());
        Assert.assertEquals(observations[1].getTime(), list.get(0).getTime());
        Assert.assertEquals(observations[0].getTime(), list.get(1).getTime());

        final SynchronousQueue<List<BuoyObservation>> queue = new SynchronousQueue<>();
        BuoyCallback callback = new BuoyCallback() {
            public void accept(@NonNull Buoy buoy, @NonNull List<BuoyObservation> observations) {
                queue.add(observations);
            }
        };

        db.getSince(buoy, now - 2, callback);
        list = queue.take();
        Assert.assertEquals(2, list.size());
        Assert.assertEquals(observations[1].getTime(), list.get(0).getTime());
        Assert.assertEquals(observations[0].getTime(), list.get(1).getTime());

        db.getMostRecent(buoy, 2, callback);
        Assert.assertEquals(2, list.size());
        Assert.assertEquals(observations[1].getTime(), list.get(0).getTime());
        Assert.assertEquals(observations[0].getTime(), list.get(1).getTime());
    }

    private static BuoyObservation newBuoyObservation(long time, double waveHeight) {
        BuoyObservation obs = new BuoyObservation();
        obs.setTime(time);
        obs.setWaveHeight(waveHeight);
        return obs;
    }

}
