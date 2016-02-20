package barlas.noaa.tide.db.sql;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import barlas.noaa.sql.SqlDbSupport;
import barlas.noaa.tide.Tide;
import barlas.noaa.tide.db.DuplicateRuleNameException;
import barlas.noaa.tide.db.InvalidRuleIdException;
import barlas.noaa.tide.db.InvalidTideStationIdException;
import barlas.noaa.tide.db.TideConfiguration;
import barlas.noaa.tide.db.TideDb;
import barlas.noaa.tide.db.TideRule;

public class SqlTideDb extends SqlDbSupport implements TideDb {

    private static final String TABLE_TIDESTATIONS = "tidestations";
    private static final String TABLE_TIDES = "tides";
    private static final String TABLE_RULES = "tiderules";
    private static final String TABLE_MEMBERS = "tiderulemembers";

    private static final String STATION_ID = "id";
    private static final String STATION_ENABLED = "enabled";

    private static final String TIDE_STATIONID = "stationid";
    private static final String TIDE_HIGH = "high";
    private static final String TIDE_LEVEL = "level";
    private static final String TIDE_TIME = "time";

    private static final String RULE_ID = "id";
    private static final String RULE_NAME = "name";
    private static final String RULE_ENABLED = "enabled";
    private static final String RULE_HIGHTIDE = "hightide";
    private static final String RULE_LOWTIDE = "lowtide";
    private static final String RULE_SOUND = "sound";

    private static final String MEMBER_RULEID = "ruleid";
    private static final String MEMBER_STATIONID = "stationid";

    @NonNull
    private final SqlTideDbHelper dbHelper;

    public SqlTideDb(@NonNull SqlTideDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    @NonNull
    @Override
    public List<TideConfiguration> getConfigurations() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] columns = {
                STATION_ID,
                STATION_ENABLED
        };

        Cursor cursor = db.query(TABLE_TIDESTATIONS, columns, null, null, null, null, null);

        List<TideConfiguration> configurations = new ArrayList<>();
        while (cursor.moveToNext()) {
            configurations.add(assembleConfiguration(cursor));
        }

        return configurations;
    }

    @NonNull
    @Override
    public List<TideConfiguration> getConfigurations(boolean enabled) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] columns = {
                STATION_ID,
                STATION_ENABLED
        };

        Cursor cursor = db.query(TABLE_TIDESTATIONS, columns, STATION_ENABLED + " = ?", new String[]{"1"}, null, null, null);

        List<TideConfiguration> configurations = new ArrayList<>();
        while (cursor.moveToNext()) {
            configurations.add(assembleConfiguration(cursor));
        }

        return configurations;
    }

    @NonNull
    @Override
    public TideConfiguration getConfiguration(@NonNull String stationId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] columns = {
                STATION_ID,
                STATION_ENABLED
        };

        Cursor cursor = db.query(TABLE_TIDESTATIONS, columns, STATION_ID + " = ?", new String[]{stationId}, null, null, null);

        if (!cursor.moveToFirst()) {
            throw new InvalidTideStationIdException(stationId);
        }

        return assembleConfiguration(cursor);
    }

    @Override
    public void updateConfiguration(@NonNull TideConfiguration configuration) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(STATION_ENABLED, configuration.isEnabled() ? 1 : 0);

        int count = db.update(TABLE_TIDESTATIONS, values, STATION_ID + " = ?", new String[]{configuration.getId()});
        if (count == 0) {
            throw new InvalidTideStationIdException(configuration.getId());
        }
    }

    @Override
    public void updateConfiguration(@NonNull String stationId, boolean enabled) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(STATION_ENABLED, enabled ? 1 : 0);

        int count = db.update(TABLE_TIDESTATIONS, values, STATION_ID + " = ?", new String[]{stationId});
        if (count == 0) {
            throw new InvalidTideStationIdException(stationId);
        }
    }

    @NonNull
    @Override
    public Map<Long, TideRule> getRules() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] columns = {
                RULE_ID,
                RULE_NAME,
                RULE_ENABLED,
                RULE_HIGHTIDE,
                RULE_LOWTIDE,
                RULE_SOUND
        };

        Cursor cursor = db.query(TABLE_RULES, columns, null, null, null, null, null);

        Map<Long, Set<String>> members = getTideRuleMembers(db);

        Map<Long, TideRule> rules = new HashMap<>();
        while (cursor.moveToNext()) {
            long ruleId = getLong(cursor, RULE_ID);
            String name = getString(cursor, RULE_NAME);
            boolean enabled = getBoolean(cursor, RULE_ENABLED);
            boolean highTide = getBoolean(cursor, RULE_HIGHTIDE);
            boolean lowTide = getBoolean(cursor, RULE_LOWTIDE);
            String sound = getString(cursor, RULE_SOUND);

            Set<String> set = members.get(ruleId);
            if (set == null) {
                set = new HashSet<>();
            }

            rules.put(ruleId, new TideRule(name, sound, set, enabled, highTide, lowTide));
        }

        return rules;
    }

    @NonNull
    @Override
    public Map<Long, TideRule> getRules(boolean enabled) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] columns = {
                RULE_ID,
                RULE_NAME,
                RULE_HIGHTIDE,
                RULE_LOWTIDE,
                RULE_SOUND
        };

        Cursor cursor = db.query(TABLE_RULES, columns, RULE_ENABLED + " = ?", new String[]{enabled ? "1" : "0"}, null, null, null);

        Map<Long, Set<String>> members = getTideRuleMembers(db);

        Map<Long, TideRule> rules = new HashMap<>();
        while (cursor.moveToNext()) {
            long ruleId = getLong(cursor, RULE_ID);
            String name = getString(cursor, RULE_NAME);
            String sound = getString(cursor, RULE_SOUND);
            boolean highTide = getBoolean(cursor, RULE_HIGHTIDE);
            boolean lowTide = getBoolean(cursor, RULE_LOWTIDE);

            Set<String> set = members.get(ruleId);
            if (set == null) {
                set = new HashSet<>();
            }

            rules.put(ruleId, new TideRule(name, sound, set, enabled, highTide, lowTide));
        }

        return rules;
    }

    @NonNull
    @Override
    public TideRule getRule(long ruleId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] columns = {
                RULE_NAME,
                RULE_ENABLED,
                RULE_HIGHTIDE,
                RULE_LOWTIDE,
                RULE_SOUND
        };

        Cursor cursor = db.query(TABLE_RULES, columns, RULE_ID + " = ?", new String[]{Long.toString(ruleId)}, null, null, null);

        if (!cursor.moveToFirst()) {
            throw new InvalidRuleIdException(ruleId);
        }

        String name = getString(cursor, RULE_NAME);
        boolean enabled = getBoolean(cursor, RULE_ENABLED);
        boolean highTide = getBoolean(cursor, RULE_HIGHTIDE);
        boolean lowTide = getBoolean(cursor, RULE_LOWTIDE);
        String sound = getString(cursor, RULE_SOUND);

        return new TideRule(name, sound, getTideRuleMembers(db, ruleId), enabled, highTide, lowTide);
    }

    @Override
    public long createRule(@NonNull TideRule rule) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(RULE_NAME, rule.getName());
            values.put(RULE_SOUND, rule.getSound());
            values.put(RULE_ENABLED, rule.isEnabled());
            values.put(RULE_HIGHTIDE, rule.isHighTide());
            values.put(RULE_LOWTIDE, rule.isLowTide());

            long ruleId = db.insertOrThrow(TABLE_RULES, null, values);

            for (String stationId : rule.getStationIds()) {
                values = new ContentValues();
                values.put(MEMBER_RULEID, ruleId);
                values.put(MEMBER_STATIONID, stationId);
                db.insertOrThrow(TABLE_MEMBERS, null, values);
            }

            db.setTransactionSuccessful();

            return ruleId;
        } catch (SQLiteConstraintException e) {
            throw new DuplicateRuleNameException(rule.getName());
        } finally {
            db.endTransaction();
        }
    }

    @Override
    public void updateRule(long ruleId, @NonNull TideRule rule) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(RULE_NAME, rule.getName());
            values.put(RULE_SOUND, rule.getSound());
            values.put(RULE_ENABLED, rule.isEnabled());
            values.put(RULE_HIGHTIDE, rule.isHighTide());
            values.put(RULE_LOWTIDE, rule.isLowTide());

            int count = db.update(TABLE_RULES, values, RULE_ID + " = ?", new String[]{Long.toString(ruleId)});
            if (count == 0) {
                throw new InvalidRuleIdException(ruleId);
            }

            db.delete(TABLE_MEMBERS, MEMBER_RULEID + " = ?", new String[]{Long.toString(ruleId)});

            for (String stationId : rule.getStationIds()) {
                values = new ContentValues();
                values.put(MEMBER_RULEID, ruleId);
                values.put(MEMBER_STATIONID, stationId);
                db.insertOrThrow(TABLE_MEMBERS, null, values);
            }

            db.setTransactionSuccessful();
        } catch (SQLiteConstraintException e) {
            throw new DuplicateRuleNameException(rule.getName());
        } finally {
            db.endTransaction();
        }
    }

    @Override
    public void updateRule(long ruleId, boolean enabled) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(RULE_ENABLED, enabled ? 1 : 0);

        int count = db.update(TABLE_RULES, values, RULE_ID + " = ?", new String[]{Long.toString(ruleId)});
        if (count == 0) {
            throw new InvalidRuleIdException(ruleId);
        }
    }

    @Override
    public void deleteRule(long ruleId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int count = db.delete(TABLE_RULES, RULE_ID + " = ?", new String[]{Long.toString(ruleId)});
        if (count == 0) {
            throw new InvalidRuleIdException(ruleId);
        }
    }

    @Override
    public void setTides(@NonNull String stationId, @NonNull List<Tide> tides) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        db.beginTransaction();
        try {
            db.delete(TABLE_TIDES, TIDE_STATIONID + " = ?", new String[] {stationId});

            for (Tide tide : tides) {
                ContentValues values = new ContentValues();
                values.put(TIDE_STATIONID, stationId);
                values.put(TIDE_TIME, tide.getTime());
                values.put(TIDE_LEVEL, tide.getLevel());
                values.put(TIDE_HIGH, tide.isHigh());
                db.insertOrThrow(TABLE_TIDES, null, values);
            }

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    @NonNull
    @Override
    public List<Tide> getTides(@NonNull String stationId, long from, long to) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] projection = {
                TIDE_TIME,
                TIDE_LEVEL,
                TIDE_HIGH,
        };

        Cursor cursor = db.query(TABLE_TIDES,
                projection,
                TIDE_STATIONID + " = ? and " + TIDE_TIME + " >= ? and " + TIDE_TIME + " <= ?",
                new String[]{stationId, Long.toString(from), Long.toString(to)},
                null,
                null,
                TIDE_TIME + " desc");


        List<Tide> list = new ArrayList<>();
        while(cursor.moveToNext()) {
            list.add(assemble(cursor));
        }

        return list;
    }

    @NonNull
    @Override
    public List<Tide> getTides(@NonNull String stationId, long time) {
        Tide previous = getPreviousTide(stationId, time);
        Tide next = getNextTide(stationId, time);
        if (previous == null || next == null) {
            return new ArrayList<>();
        }

        List<Tide> tides = new ArrayList<>();
        tides.add(previous);
        tides.add(next);
        return tides;
    }

    @NonNull
    @Override
    public List<Tide> getTides(@NonNull String stationId, long time, int count) {
        List<Tide> previous = getPreviousTides(stationId, time, count);
        List<Tide> next = getNextTides(stationId, time, count);
        if (previous.size() < count || next.size() < count) {
            return new ArrayList<>();
        }

        // change from desc to asc
        Collections.reverse(previous);

        List<Tide> tides = new ArrayList<>();
        tides.addAll(previous);
        tides.addAll(next);
        return tides;
    }

    @Nullable
    @Override
    public Tide getLastTide(@NonNull String stationId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] projection = {
                TIDE_TIME,
                TIDE_LEVEL,
                TIDE_HIGH,
        };

        Cursor cursor = db.query (
                TABLE_TIDES,
                projection,
                TIDE_STATIONID + " = ?",
                new String[] {stationId},
                null,
                null,
                TIDE_TIME + " desc",
                "1");

        return cursor.moveToFirst() ? assemble(cursor) : null;
    }

    @Nullable
    @Override
    public Tide getNextTide(@NonNull String stationId, long time) {
        List<Tide> tides = getNextTides(stationId, time, 1);
        return tides.isEmpty() ? null : tides.get(0);
    }

    @NonNull
    @Override
    public List<Tide> getNextTides(@NonNull String stationId, long time, int count) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] projection = {
                TIDE_TIME,
                TIDE_LEVEL,
                TIDE_HIGH,
        };

        Cursor cursor = db.query (
                TABLE_TIDES,
                projection,
                TIDE_STATIONID + " = ? and " + TIDE_TIME + " >= ?",
                new String[] {stationId, Long.toString(time)},
                null,
                null,
                TIDE_TIME + " asc",
                "" + count);

        List<Tide> list = new ArrayList<>();
        while(cursor.moveToNext()) {
            list.add(assemble(cursor));
        }

        return list;
    }

    @Nullable
    @Override
    public Tide getPreviousTide(@NonNull String stationId, long time) {
        List<Tide> tides = getPreviousTides(stationId, time, 1);
        return tides.isEmpty() ? null : tides.get(0);
    }

    @NonNull
    @Override
    public List<Tide> getPreviousTides(@NonNull String stationId, long time, int count) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] projection = {
                TIDE_TIME,
                TIDE_LEVEL,
                TIDE_HIGH,
        };

        Cursor cursor = db.query (
                TABLE_TIDES,
                projection,
                TIDE_STATIONID + " = ? and " + TIDE_TIME + " < ?",
                new String[] {stationId, Long.toString(time)},
                null,
                null,
                TIDE_TIME + " desc",
                "" + count);

        List<Tide> list = new ArrayList<>();
        while(cursor.moveToNext()) {
            list.add(assemble(cursor));
        }

        return list;
    }

    private static Set<String> getTideRuleMembers(SQLiteDatabase db, long ruleId) {
        String[] columns = {MEMBER_STATIONID};

        Cursor cursor = db.query(TABLE_MEMBERS, columns, MEMBER_RULEID + " = ?", new String[]{Long.toString(ruleId)}, null, null, null);

        Set<String> stationIds = new HashSet<>();
        while (cursor.moveToNext()) {
            stationIds.add(getString(cursor, MEMBER_STATIONID));
        }

        return stationIds;
    }

    private static Map<Long, Set<String>> getTideRuleMembers(SQLiteDatabase db) {
        String[] columns = {
                MEMBER_RULEID,
                MEMBER_STATIONID
        };

        Cursor cursor = db.query(TABLE_MEMBERS, columns, null, null, null, null, null);

        Map<Long, Set<String>> map = new HashMap<>();
        while (cursor.moveToNext()) {
            long ruleId = getLong(cursor, MEMBER_RULEID);

            Set<String> stationIds = map.get(ruleId);
            if (stationIds == null) {
                stationIds = new HashSet<>();
                map.put(ruleId, stationIds);
            }

            stationIds.add(getString(cursor, MEMBER_STATIONID));
        }

        return map;
    }

    private Tide assemble(Cursor cursor) {
        return new Tide(getLong(cursor, TIDE_TIME), getDouble(cursor, TIDE_LEVEL), getBoolean(cursor, TIDE_HIGH));
    }

    private static TideConfiguration assembleConfiguration(Cursor cursor) {
        return new TideConfiguration(getString(cursor, STATION_ID), getBoolean(cursor, STATION_ENABLED));
    }
}
