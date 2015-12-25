package barlas.noaa.buoy.task.impl;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.annotation.Size;
import android.test.AndroidTestCase;

import junit.framework.Assert;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyCallback;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.client.BuoyClient;
import barlas.noaa.buoy.db.BuoyDb;
import barlas.noaa.buoy.repository.BuoyRepository;
import barlas.noaa.buoy.repository.memory.InMemoryBuoyRepository;
import barlas.noaa.logger.Logger;

public class BuoyTaskImplTest extends AndroidTestCase {

    public void testTask() {
        Buoy bodegaBay = new Buoy("46013", "Bodega Bay", 38.242, -123.301);

        long now = System.currentTimeMillis();
        List<BuoyObservation> list = Collections.singletonList(newBuoyObservation(now, 10.0));
        Map<Buoy, List<BuoyObservation>> map = Collections.singletonMap(bodegaBay, list);

        BuoyRepository repository = new InMemoryBuoyRepository(new Buoy[] {bodegaBay});
        TestBuoyDb db = new TestBuoyDb();
        TestBuoyClient client = new TestBuoyClient(map);
        TestBuoyCallback callback = new TestBuoyCallback();

        BuoyTaskImpl task = new BuoyTaskImpl(getContext(), new TestLogger(), repository, db, client);
        task.register(callback);

        task.disable(bodegaBay);
        task.run();
        Assert.assertTrue(db.map.isEmpty());
        Assert.assertNull(callback.buoy);
        Assert.assertNull(callback.observations);

        task.enable(bodegaBay);
        task.run();
        Assert.assertEquals(bodegaBay, callback.buoy);
        Assert.assertEquals(list, callback.observations);
        Assert.assertEquals(1, db.map.size());
        Assert.assertEquals(bodegaBay, db.map.keySet().iterator().next());
        Assert.assertEquals(1, db.map.values().iterator().next().size());
    }

    private static BuoyObservation newBuoyObservation(long time, double waveHeight) {
        BuoyObservation obs = new BuoyObservation();
        obs.setTime(time);
        obs.setWaveHeight(waveHeight);
        return obs;
    }

    static class TestBuoyDb implements BuoyDb {
        final Map<Buoy, List<BuoyObservation>> map = new ConcurrentHashMap<>();
        @Override
        public void set(@NonNull Buoy buoy, @NonNull List<BuoyObservation> observations) {
            List<BuoyObservation> copy = new ArrayList<>(observations);
            Collections.sort(copy, new Comparator<BuoyObservation>() {
                @Override
                public int compare(BuoyObservation lhs, BuoyObservation rhs) {
                    return Long.valueOf(rhs.getTime()).compareTo(lhs.getTime());
                }
            });
            map.put(buoy, copy);
        }
        @Override
        public @Nullable BuoyObservation getMostRecent(@NonNull Buoy buoy) {
            List<BuoyObservation> observations = map.get(buoy);
            return observations == null || observations.isEmpty() ? null : observations.get(0);
        }
        @Override
        public @NonNull List<BuoyObservation> getMostRecent(@NonNull Buoy buoy, @Size(min = 1) int count) {return null;}
        @Override
        public @NonNull List<BuoyObservation> getSince(@NonNull Buoy buoy, long time) {return null;}
        @Override
        public void getSince(@NonNull Buoy buoy, long time, @NonNull BuoyCallback callback) {}
        @Override
        public void getMostRecent(@NonNull Buoy buoy, @Size(min = 1) int count, @NonNull BuoyCallback callback) {}
    }

    static class TestBuoyClient implements BuoyClient {
        final Map<Buoy, List<BuoyObservation>> observations;
        TestBuoyClient(Map<Buoy, List<BuoyObservation>> observations) {
            this.observations = observations;
        }
        @Override
        public @NonNull List<BuoyObservation> getFiveDay(@NonNull Buoy buoy) throws IOException {return null;}
        @Override
        public @NonNull List<BuoyObservation> getFortyFiveDay(@NonNull Buoy buoy) throws IOException {
            return observations.get(buoy);
        }
    }

    static class TestBuoyCallback implements BuoyCallback {
        Buoy buoy;
        List<BuoyObservation> observations;
        @Override
        public void accept(@NonNull Buoy buoy, @NonNull List<BuoyObservation> observations) {
            this.buoy = buoy;
            this.observations = observations;
        }
    }

    static class TestLogger implements Logger {
        @Override
        public void debug(@NonNull String message) {}
        @Override
        public void info(@NonNull String message) {}
        @Override
        public void warn(@NonNull String message) {}
        @Override
        public void error(@NonNull String message) {}
        @Override
        public void error(@NonNull String message, @NonNull Throwable t) {}
        @NonNull
        @Override
        public List<String> logs() { return null; }
    }

}
