package barlas.noaa.buoy.task;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.annotation.Size;
import android.test.AndroidTestCase;

import junit.framework.Assert;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyConfiguration;
import barlas.noaa.buoy.BuoyExpression;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.BuoyRule;
import barlas.noaa.buoy.client.BuoyClient;
import barlas.noaa.buoy.db.BuoyDb;
import barlas.noaa.http.Modified;
import barlas.noaa.logger.Logger;

public class BuoyTaskTest extends AndroidTestCase {

    public void testTask() throws IOException {
        Buoy buoy = new Buoy(38.242, -123.301, "1234", "Test", "Test");

        long now = System.currentTimeMillis();
        List<BuoyObservation> list = Collections.singletonList(newBuoyObservation(now, 10.0));
        Map<String, List<BuoyObservation>> map = Collections.singletonMap(buoy.getId(), list);

        TestBuoyDb db = new TestBuoyDb();
        TestBuoyClient client = new TestBuoyClient(map);

        BuoyTask task = new BuoyTask(getContext(), new TestLogger(), db, client);

        task.execute();
        Assert.assertTrue(db.map.isEmpty());

        db.configurations = Collections.singletonList(new BuoyConfiguration(buoy.getId(), true));
        task.execute();
        Assert.assertEquals(1, db.map.size());
        Assert.assertEquals(buoy.getId(), db.map.keySet().iterator().next());
        Assert.assertEquals(1, db.map.values().iterator().next().size());
    }

    private static BuoyObservation newBuoyObservation(long time, double waveHeight) {
        BuoyObservation obs = new BuoyObservation();
        obs.setTime(time);
        obs.setWaveHeight(waveHeight);
        return obs;
    }

    static class TestBuoyDb implements BuoyDb {
        List<BuoyConfiguration> configurations = new ArrayList<>();
        final Map<String, List<BuoyObservation>> map = new ConcurrentHashMap<>();

        @NonNull
        @Override
        public List<BuoyConfiguration> getConfigurations() {
            return null;
        }

        @NonNull
        @Override
        public List<BuoyConfiguration> getConfigurations(boolean enabled) {
            return configurations;
        }

        @NonNull
        @Override
        public BuoyConfiguration getConfiguration(@NonNull String buoyId) {
            return null;
        }

        @Override
        public void updateConfiguration(@NonNull BuoyConfiguration configuration) {

        }

        @NonNull
        @Override
        public Map<Long, BuoyRule> getRules() {
            return null;
        }

        @NonNull
        @Override
        public Map<Long, BuoyRule> getRules(boolean enabled) {
            return new HashMap<>();
        }

        @NonNull
        @Override
        public BuoyRule getRule(long ruleId) {
            return null;
        }

        @Override
        public long createRule(@NonNull String name) {
            return 0;
        }

        @Override
        public void updateRule(long ruleId, @NonNull String name) {

        }

        @Override
        public void updateRule(long ruleId, boolean enabled) {

        }

        @Override
        public void updateRule(long ruleId, @NonNull Set<String> buoyIds) {

        }

        @Override
        public void updateRule(long ruleId, @NonNull List<BuoyExpression> expressions) {

        }

        @Override
        public void deleteRule(long ruleId) {

        }

        @Override
        public void deleteRules() {

        }

        @Override
        public void setObservations(@NonNull String buoyId, @NonNull List<BuoyObservation> observations) {
            List<BuoyObservation> copy = new ArrayList<>(observations);
            Collections.sort(copy, new Comparator<BuoyObservation>() {
                @Override
                public int compare(BuoyObservation lhs, BuoyObservation rhs) {
                    return Long.valueOf(rhs.getTime()).compareTo(lhs.getTime());
                }
            });
            map.put(buoyId, copy);
        }

        @Nullable
        @Override
        public BuoyObservation getObservation(@NonNull String buoyId) {
            List<BuoyObservation> observations = map.get(buoyId);
            return observations == null || observations.isEmpty() ? null : observations.get(0);
        }

        @NonNull
        @Override
        public Map<String, BuoyObservation> getObservations(boolean enabled) {
            return null;
        }

        @NonNull
        @Override
        public List<BuoyObservation> getObservations(@NonNull String buoyId, @Size(min = 1) int count) {
            return null;
        }

        @NonNull
        @Override
        public List<BuoyObservation> getObservations(@NonNull String buoyId, long time) {
            return null;
        }

        @Override
        public void updateRuleSound(long ruleId, @Nullable String sound) {

        }
    }

    static class TestBuoyClient implements BuoyClient {
        final Map<String, List<BuoyObservation>> observations;
        TestBuoyClient(Map<String, List<BuoyObservation>> observations) {
            this.observations = observations;
        }
        @Override
        public @NonNull List<BuoyObservation> getFiveDay(@NonNull String buoyId) throws IOException {return null;}
        @Override
        public @NonNull List<BuoyObservation> getFortyFiveDay(@NonNull String buoyId) throws IOException {
            return observations.get(buoyId);
        }

        @Nullable
        @Override
        public Modified<List<BuoyObservation>> getFortyFiveDayIfModified(@NonNull String buoyId, @Nullable String lastModified) throws IOException {
            return new Modified<List<BuoyObservation>>("Wed, 03 Feb 2016 21:08:48 GMT", new ArrayList<BuoyObservation>(observations.get(buoyId)));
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
