package barlas.noaa.buoy.db.sql;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import barlas.noaa.buoy.BuoyConfiguration;
import barlas.noaa.buoy.BuoyExpression;
import barlas.noaa.buoy.BuoyFunction;
import barlas.noaa.buoy.BuoyFunctionOperand;
import barlas.noaa.buoy.BuoyLiteralOperand;
import barlas.noaa.buoy.BuoyMetric;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.BuoyOperand;
import barlas.noaa.buoy.BuoyOperator;
import barlas.noaa.buoy.BuoyRule;
import barlas.noaa.buoy.db.BuoyDb;
import barlas.noaa.buoy.db.InvalidBuoyIdException;
import barlas.noaa.buoy.db.DuplicateRuleNameException;
import barlas.noaa.buoy.db.InvalidRuleIdException;
import barlas.noaa.sql.SqlDbSupport;

public class SqlBuoyDb extends SqlDbSupport implements BuoyDb {

    private static final String TABLE_BUOYS = "buoys";
    private static final String TABLE_RULES = "buoyrules";
    private static final String TABLE_MEMBERS = "buoyrulemembers";
    private static final String TABLE_EXPRESSIONS = "buoyexpressions";
    private static final String TABLE_OBSERVATIONS = "buoyobservations";

    private static final String BUOY_ID = "id";
    private static final String BUOY_ENABLED = "enabled";

    private static final String RULE_ID = "id";
    private static final String RULE_NAME = "name";
    private static final String RULE_ENABLED = "enabled";
    private static final String RULE_SOUND = "sound";

    private static final String MEMBER_RULEID = "ruleid";
    private static final String MEMBER_BUOYID = "buoyid";

    private static final String EXPRESSION_RULEID = "ruleid";
    private static final String EXPRESSION_OPERATOR = "operator";
    private static final String EXPRESSION_LEFTMETRIC = "leftmetric";
    private static final String EXPRESSION_LEFTFUNCTION = "leftfunction";
    private static final String EXPRESSION_LEFTFROM = "leftfrom";
    private static final String EXPRESSION_LEFTTO = "leftto";
    private static final String EXPRESSION_LEFTLITERAL = "leftliteral";
    private static final String EXPRESSION_RIGHTMETRIC = "rightmetric";
    private static final String EXPRESSION_RIGHTFUNCTION = "rightfunction";
    private static final String EXPRESSION_RIGHTFROM = "rightfrom";
    private static final String EXPRESSION_RIGHTTO = "rightto";
    private static final String EXPRESSION_RIGHTLITERAL = "rightliteral";

    private static final String OBSERVATION_BUOYID = "buoyid";
    private static final String OBSERVATION_TIME = "time";
    private static final String OBSERVATION_WINDDIRECTION = "winddirection";
    private static final String OBSERVATION_WINDSPEED = "windspeed";
    private static final String OBSERVATION_WINDGUSTSPEED = "windgustspeed";
    private static final String OBSERVATION_WAVEHEIGHT = "waveheight";
    private static final String OBSERVATION_WAVEDIRECTION = "wavedirection";
    private static final String OBSERVATION_DOMINANTPERIOD = "dominantperiod";
    private static final String OBSERVATION_AVERAGEPERIOD = "averageperiod";
    private static final String OBSERVATION_AIRTEMPERATURE = "airtemperature";
    private static final String OBSERVATION_WATERTEMPERATURE = "watertemperature";

    @NonNull
    private final SqlBuoyDbHelper dbHelper;

    public SqlBuoyDb(@NonNull SqlBuoyDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    @NonNull
    @Override
    public List<BuoyConfiguration> getConfigurations() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] columns = {
                BUOY_ID,
                BUOY_ENABLED
        };

        Cursor cursor = db.query(TABLE_BUOYS, columns, null, null, null, null, null);

        List<BuoyConfiguration> configurations = new ArrayList<>();
        while (cursor.moveToNext()) {
            configurations.add(assembleConfiguration(cursor));
        }

        return configurations;
    }

    @NonNull
    @Override
    public List<BuoyConfiguration> getConfigurations(boolean enabled) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] columns = {
                BUOY_ID,
                BUOY_ENABLED
        };

        Cursor cursor = db.query(TABLE_BUOYS, columns, BUOY_ENABLED + " = ?", new String[]{"1"}, null, null, null);

        List<BuoyConfiguration> configurations = new ArrayList<>();
        while (cursor.moveToNext()) {
            configurations.add(assembleConfiguration(cursor));
        }

        return configurations;
    }

    @NonNull
    @Override
    public BuoyConfiguration getConfiguration(@NonNull String buoyId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] columns = {
                BUOY_ID,
                BUOY_ENABLED
        };

        Cursor cursor = db.query(TABLE_BUOYS, columns, BUOY_ID + " = ?", new String[]{buoyId}, null, null, null);

        if (!cursor.moveToFirst()) {
            throw new InvalidBuoyIdException(buoyId);
        }

        return assembleConfiguration(cursor);
    }

    @Override
    public void updateConfiguration(@NonNull BuoyConfiguration configuration) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(BUOY_ENABLED, configuration.isEnabled() ? 1 : 0);

        int count = db.update(TABLE_BUOYS, values, BUOY_ID + " = ?", new String[]{configuration.getId()});
        if (count == 0) {
            throw new InvalidBuoyIdException(configuration.getId());
        }
    }

    @NonNull
    @Override
    public Map<Long, BuoyRule> getRules() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] columns = {
                RULE_ID,
                RULE_NAME,
                RULE_ENABLED,
                RULE_SOUND
        };

        Cursor cursor = db.query(TABLE_RULES, columns, null, null, null, null, null);

        Map<Long, List<BuoyExpression>> expressions = getBuoyExpressions(db);
        Map<Long, Set<String>> members = getBuoyRuleMembers(db);

        Map<Long, BuoyRule> rules = new HashMap<>();
        while (cursor.moveToNext()) {
            long ruleId = getLong(cursor, RULE_ID);
            String name = getString(cursor, RULE_NAME);
            boolean enabled = getBoolean(cursor, RULE_ENABLED);
            String sound = getString(cursor, RULE_SOUND);

            List<BuoyExpression> list = expressions.get(ruleId);
            if (list == null) {
                list = new ArrayList<>();
            }

            Set<String> set = members.get(ruleId);
            if (set == null) {
                set = new HashSet<>();
            }

            rules.put(ruleId, new BuoyRule(name, list, set, enabled, sound));
        }

        return rules;
    }

    @NonNull
    @Override
    public Map<Long, BuoyRule> getRules(boolean enabled) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] columns = {
                RULE_ID,
                RULE_NAME,
                RULE_SOUND
        };

        Cursor cursor = db.query(TABLE_RULES, columns, RULE_ENABLED + " = ?", new String[]{enabled ? "1" : "0"}, null, null, null);

        Map<Long, List<BuoyExpression>> expressions = getBuoyExpressions(db);
        Map<Long, Set<String>> members = getBuoyRuleMembers(db);

        Map<Long, BuoyRule> rules = new HashMap<>();
        while (cursor.moveToNext()) {
            long ruleId = getLong(cursor, RULE_ID);
            String name = getString(cursor, RULE_NAME);
            String sound = getString(cursor, RULE_SOUND);

            List<BuoyExpression> list = expressions.get(ruleId);
            if (list == null) {
                list = new ArrayList<>();
            }

            Set<String> set = members.get(ruleId);
            if (set == null) {
                set = new HashSet<>();
            }

            rules.put(ruleId, new BuoyRule(name, list, set, enabled, sound));
        }

        return rules;
    }

    @NonNull
    @Override
    public BuoyRule getRule(long ruleId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] columns = {
                RULE_NAME,
                RULE_ENABLED,
                RULE_SOUND
        };

        Cursor cursor = db.query(TABLE_RULES, columns, RULE_ID + " = ?", new String[]{Long.toString(ruleId)}, null, null, null);

        if (!cursor.moveToFirst()) {
            throw new InvalidRuleIdException(ruleId);
        }

        String name = getString(cursor, RULE_NAME);
        boolean enabled = getBoolean(cursor, RULE_ENABLED);
        String sound = getString(cursor, RULE_SOUND);

        return new BuoyRule(name, getBuoyExpressions(db, ruleId), getBuoyRuleMembers(db, ruleId), enabled, sound);
    }

    @Override
    public long createRule(@NonNull String name) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(RULE_NAME, name);
        values.put(RULE_ENABLED, 1);

        try {
            return db.insertOrThrow(TABLE_RULES, null, values);
        } catch (SQLiteConstraintException e) {
            throw new DuplicateRuleNameException(name);
        }
    }

    @Override
    public long createRule(@NonNull BuoyRule rule) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(RULE_NAME, rule.getName());
            values.put(RULE_SOUND, rule.getSound());
            values.put(RULE_ENABLED, rule.isEnabled() ? 1 : 0);
            long ruleId = db.insertOrThrow(TABLE_RULES, null, values);

            for (String buoyId : rule.getBuoyIds()) {
                values = new ContentValues();
                values.put(MEMBER_RULEID, ruleId);
                values.put(MEMBER_BUOYID, buoyId);
                db.insertOrThrow(TABLE_MEMBERS, null, values);
            }

            for (BuoyExpression expression : rule.getExpressions()) {
                values = new ContentValues();
                values.put(EXPRESSION_RULEID, ruleId);
                values.put(EXPRESSION_OPERATOR, expression.getOperator().name());
                serialize(true, expression.getLeft(), values);
                serialize(false, expression.getRight(), values);
                db.insertOrThrow(TABLE_EXPRESSIONS, null, values);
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
    public void updateRule(long ruleId, @NonNull BuoyRule rule) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(RULE_NAME, rule.getName());
            values.put(RULE_SOUND, rule.getSound());
            values.put(RULE_ENABLED, rule.isEnabled() ? 1 : 0);

            int count = db.update(TABLE_RULES, values, RULE_ID + " = ?", new String[]{Long.toString(ruleId)});
            if (count == 0) {
                throw new InvalidRuleIdException(ruleId);
            }

            db.delete(TABLE_MEMBERS, MEMBER_RULEID + " = ?", new String[]{Long.toString(ruleId)});

            for (String buoyId : rule.getBuoyIds()) {
                values = new ContentValues();
                values.put(MEMBER_RULEID, ruleId);
                values.put(MEMBER_BUOYID, buoyId);
                db.insertOrThrow(TABLE_MEMBERS, null, values);
            }

            db.delete(TABLE_EXPRESSIONS, EXPRESSION_RULEID + " = ?", new String[]{Long.toString(ruleId)});

            for (BuoyExpression expression : rule.getExpressions()) {
                values = new ContentValues();
                values.put(EXPRESSION_RULEID, ruleId);
                values.put(EXPRESSION_OPERATOR, expression.getOperator().name());
                serialize(true, expression.getLeft(), values);
                serialize(false, expression.getRight(), values);
                db.insertOrThrow(TABLE_EXPRESSIONS, null, values);
            }

            db.setTransactionSuccessful();
        } catch (SQLiteConstraintException e) {
            throw new DuplicateRuleNameException(rule.getName());
        } finally {
            db.endTransaction();
        }
    }

    @Override
    public void updateRule(long ruleId, @NonNull String name) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(RULE_NAME, name);

        try {
            int count = db.update(TABLE_RULES, values, RULE_ID + " = ?", new String[]{Long.toString(ruleId)});
            if (count == 0) {
                throw new InvalidRuleIdException(ruleId);
            }
        } catch (SQLiteConstraintException e) {
            throw new DuplicateRuleNameException(name);
        }
    }

    @Override
    public void updateRuleSound(long ruleId, @Nullable String sound) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(RULE_SOUND, sound);

        int count = db.update(TABLE_RULES, values, RULE_ID + " = ?", new String[]{Long.toString(ruleId)});
        if (count == 0) {
            throw new InvalidRuleIdException(ruleId);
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
    public void updateRule(long ruleId, @NonNull Set<String> buoyIds) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        db.beginTransaction();
        try {
            db.delete(TABLE_MEMBERS, MEMBER_RULEID + " = ?", new String[]{Long.toString(ruleId)});

            for (String buoyId : buoyIds) {
                ContentValues values = new ContentValues();
                values.put(MEMBER_RULEID, ruleId);
                values.put(MEMBER_BUOYID, buoyId);

                try {
                    db.insertOrThrow(TABLE_MEMBERS, null, values);
                } catch (SQLiteConstraintException e) {
                    throw new InvalidRuleIdException(ruleId);
                }
            }

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    @Override
    public void updateRule(long ruleId, @NonNull List<BuoyExpression> expressions) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        db.beginTransaction();
        try {
            db.delete(TABLE_EXPRESSIONS, EXPRESSION_RULEID + " = ?", new String[]{Long.toString(ruleId)});

            for (BuoyExpression expression : expressions) {
                ContentValues values = new ContentValues();
                values.put(EXPRESSION_RULEID, ruleId);
                values.put(EXPRESSION_OPERATOR, expression.getOperator().name());
                serialize(true, expression.getLeft(), values);
                serialize(false, expression.getRight(), values);

                try {
                    db.insertOrThrow(TABLE_EXPRESSIONS, null, values);
                } catch (Exception e) {
                    throw new InvalidRuleIdException(ruleId);
                }
            }

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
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
    public void deleteRules() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(TABLE_RULES, null, null);
    }

    private static BuoyConfiguration assembleConfiguration(Cursor cursor) {
        return new BuoyConfiguration(getString(cursor, BUOY_ID), getBoolean(cursor, BUOY_ENABLED));
    }

    @Override
    public void setObservations(@NonNull String buoyId, @NonNull List<BuoyObservation> observations) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        db.beginTransaction();
        try {
            db.delete(TABLE_OBSERVATIONS, OBSERVATION_BUOYID + " = ?", new String[]{buoyId});

            for (BuoyObservation observation : observations) {
                ContentValues values = new ContentValues();
                values.put(OBSERVATION_BUOYID, buoyId);
                values.put(OBSERVATION_TIME, observation.getTime());
                values.put(OBSERVATION_WINDDIRECTION, observation.getWindDirection());
                values.put(OBSERVATION_WINDSPEED, observation.getWindSpeed());
                values.put(OBSERVATION_WINDGUSTSPEED, observation.getWindGustSpeed());
                values.put(OBSERVATION_WAVEHEIGHT, observation.getWaveHeight());
                values.put(OBSERVATION_WAVEDIRECTION, observation.getWaveDirection());
                values.put(OBSERVATION_DOMINANTPERIOD, observation.getDominantPeriod());
                values.put(OBSERVATION_AVERAGEPERIOD, observation.getAveragePeriod());
                values.put(OBSERVATION_AIRTEMPERATURE, observation.getAirTemperature());
                values.put(OBSERVATION_WATERTEMPERATURE, observation.getWaterTemperature());

                try {
                    db.insertOrThrow(TABLE_OBSERVATIONS, null, values);
                } catch (Exception e) {
                    throw new InvalidBuoyIdException(buoyId);
                }
            }

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    @Override
    @Nullable
    public BuoyObservation getObservation(@NonNull String buoyId) {
        List<BuoyObservation> list = getObservations(buoyId, 1);
        return list.isEmpty() ? null : list.get(0);
    }

    @NonNull
    @Override
    public Map<String, BuoyObservation> getObservations(boolean enabled) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String sql = "select bob.* from " +
                "buoyobservations bob, " +
                "(select buoyid, max(time) as time from buoys b inner join buoyobservations bo on b.id = bo.buoyid and b.enabled = ? group by buoyid) t " +
                "where bob.buoyid = t.buoyid and bob.time = t.time";

        Cursor cursor = db.rawQuery(sql, new String[]{enabled ? "1" : "0"});

        Map<String, BuoyObservation> map = new HashMap<>();
        while (cursor.moveToNext()) {
            String buoyId = getString(cursor, OBSERVATION_BUOYID);
            BuoyObservation observation = assembleBuoyObservation(cursor);
            map.put(buoyId, observation);
        }

        return map;
    }

    @Override
    @NonNull
    public List<BuoyObservation> getObservations(@NonNull String buoyId, int count) {
        return getObservations(OBSERVATION_BUOYID + " = ?", new String[]{buoyId}, Integer.toString(count));
    }

    @Override
    @NonNull
    public List<BuoyObservation> getObservations(@NonNull String buoyId, long time) {
        return getObservations(OBSERVATION_BUOYID + " = ? and " + OBSERVATION_TIME + " > ?", new String[]{buoyId, Long.toString(time)}, null);
    }

    @Override
    @NonNull
    public List<BuoyObservation> getObservations(@NonNull String buoyId, long time, int count) {
        return getObservations(OBSERVATION_BUOYID + " = ? and " + OBSERVATION_TIME + " > ?", new String[]{buoyId, Long.toString(time)}, Integer.toString(count));
    }

    private List<BuoyObservation> getObservations(String selection, String[] selectionArgs, String limit) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] projection = {
                OBSERVATION_TIME,
                OBSERVATION_WINDDIRECTION,
                OBSERVATION_WINDSPEED,
                OBSERVATION_WINDGUSTSPEED,
                OBSERVATION_WAVEHEIGHT,
                OBSERVATION_WAVEDIRECTION,
                OBSERVATION_DOMINANTPERIOD,
                OBSERVATION_AVERAGEPERIOD,
                OBSERVATION_AIRTEMPERATURE,
                OBSERVATION_WATERTEMPERATURE
        };

        Cursor cursor = db.query(TABLE_OBSERVATIONS, projection, selection, selectionArgs, null, null, OBSERVATION_TIME + " desc", limit);

        List<BuoyObservation> list = new ArrayList<>();
        while (cursor.moveToNext()) {
            list.add(assembleBuoyObservation(cursor));
        }

        return list;
    }

    private static Set<String> getBuoyRuleMembers(SQLiteDatabase db, long ruleId) {
        String[] columns = {MEMBER_BUOYID};

        Cursor cursor = db.query(TABLE_MEMBERS, columns, MEMBER_RULEID + " = ?", new String[]{Long.toString(ruleId)}, null, null, null);

        Set<String> buoyIds = new HashSet<>();
        while (cursor.moveToNext()) {
            buoyIds.add(getString(cursor, MEMBER_BUOYID));
        }

        return buoyIds;
    }

    private static Map<Long, Set<String>> getBuoyRuleMembers(SQLiteDatabase db) {
        String[] columns = {
                MEMBER_RULEID,
                MEMBER_BUOYID
        };

        Cursor cursor = db.query(TABLE_MEMBERS, columns, null, null, null, null, null);

        Map<Long, Set<String>> map = new HashMap<>();
        while (cursor.moveToNext()) {
            long ruleId = getLong(cursor, MEMBER_RULEID);

            Set<String> buoyIds = map.get(ruleId);
            if (buoyIds == null) {
                buoyIds = new HashSet<>();
                map.put(ruleId, buoyIds);
            }

            buoyIds.add(getString(cursor, MEMBER_BUOYID));
        }

        return map;
    }

    private static List<BuoyExpression> getBuoyExpressions(SQLiteDatabase db, long ruleId) {
        String[] columns = {
                EXPRESSION_OPERATOR,
                EXPRESSION_LEFTMETRIC,
                EXPRESSION_LEFTFUNCTION,
                EXPRESSION_LEFTFROM,
                EXPRESSION_LEFTTO,
                EXPRESSION_LEFTLITERAL,
                EXPRESSION_RIGHTMETRIC,
                EXPRESSION_RIGHTFUNCTION,
                EXPRESSION_RIGHTFROM,
                EXPRESSION_RIGHTTO,
                EXPRESSION_RIGHTLITERAL
        };

        Cursor cursor = db.query(TABLE_EXPRESSIONS, columns, EXPRESSION_RULEID + " = ?", new String[]{Long.toString(ruleId)}, null, null, null);

        List<BuoyExpression> expressions = new ArrayList<>();
        while (cursor.moveToNext()) {
            expressions.add(assembleBuoyExpression(cursor));
        }

        return expressions;
    }

    private static Map<Long, List<BuoyExpression>> getBuoyExpressions(SQLiteDatabase db) {
        String[] columns = {
                EXPRESSION_RULEID,
                EXPRESSION_OPERATOR,
                EXPRESSION_LEFTMETRIC,
                EXPRESSION_LEFTFUNCTION,
                EXPRESSION_LEFTFROM,
                EXPRESSION_LEFTTO,
                EXPRESSION_LEFTLITERAL,
                EXPRESSION_RIGHTMETRIC,
                EXPRESSION_RIGHTFUNCTION,
                EXPRESSION_RIGHTFROM,
                EXPRESSION_RIGHTTO,
                EXPRESSION_RIGHTLITERAL
        };

        Cursor cursor = db.query(TABLE_EXPRESSIONS, columns, null, null, null, null, null);

        Map<Long, List<BuoyExpression>> map = new HashMap<>();
        while (cursor.moveToNext()) {
            long ruleId = getLong(cursor, EXPRESSION_RULEID);

            List<BuoyExpression> expressions = map.get(ruleId);
            if (expressions == null) {
                expressions = new ArrayList<>();
                map.put(ruleId, expressions);
            }

            expressions.add(assembleBuoyExpression(cursor));
        }

        return map;
    }

    private static BuoyObservation assembleBuoyObservation(Cursor cursor) {
        BuoyObservation observation = new BuoyObservation();
        observation.setTime(getLong(cursor, OBSERVATION_TIME));
        observation.setWindDirection(getInt(cursor, OBSERVATION_WINDDIRECTION));
        observation.setWaveDirection(getInt(cursor, OBSERVATION_WAVEDIRECTION));
        observation.setDominantPeriod(getDouble(cursor, OBSERVATION_DOMINANTPERIOD));
        observation.setAveragePeriod(getDouble(cursor, OBSERVATION_AVERAGEPERIOD));
        observation.setWindSpeed(getDouble(cursor, OBSERVATION_WINDSPEED));
        observation.setWindGustSpeed(getDouble(cursor, OBSERVATION_WINDGUSTSPEED));
        observation.setWaveHeight(getDouble(cursor, OBSERVATION_WAVEHEIGHT));
        observation.setAirTemperature(getDouble(cursor, OBSERVATION_AIRTEMPERATURE));
        observation.setWaterTemperature(getDouble(cursor, OBSERVATION_WATERTEMPERATURE));
        return observation;
    }

    private void serialize(boolean left, BuoyOperand operand, ContentValues values) {
        if (operand instanceof BuoyLiteralOperand) {
            BuoyLiteralOperand literal = (BuoyLiteralOperand) operand;
            values.put(left ? EXPRESSION_LEFTLITERAL : EXPRESSION_RIGHTLITERAL, literal.getLiteral());
        }
        if (operand instanceof BuoyFunctionOperand) {
            BuoyFunctionOperand function = (BuoyFunctionOperand) operand;
            values.put(left ? EXPRESSION_LEFTMETRIC : EXPRESSION_RIGHTMETRIC, function.getMetric().name());
            values.put(left ? EXPRESSION_LEFTFUNCTION : EXPRESSION_RIGHTFUNCTION, function.getFunction().name());
            values.put(left ? EXPRESSION_LEFTFROM : EXPRESSION_RIGHTFROM, function.getFrom());
            values.put(left ? EXPRESSION_LEFTTO : EXPRESSION_RIGHTTO, function.getTo());
        }
    }

    private static BuoyExpression assembleBuoyExpression(Cursor cursor) {
        String operator = getString(cursor, EXPRESSION_OPERATOR);
        BuoyOperand left = assembleBuoyOperand(true, cursor);
        BuoyOperand right = assembleBuoyOperand(false, cursor);
        return new BuoyExpression(BuoyOperator.valueOf(operator), left, right);
    }

    private static BuoyOperand assembleBuoyOperand(boolean left, Cursor cursor) {
        Double literal = getDouble(cursor, left ? EXPRESSION_LEFTLITERAL : EXPRESSION_RIGHTLITERAL);
        String aggregateFunction = getString(cursor, left ? EXPRESSION_LEFTFUNCTION : EXPRESSION_RIGHTFUNCTION);
        String metric = getString(cursor, left ? EXPRESSION_LEFTMETRIC : EXPRESSION_RIGHTMETRIC);
        Integer from = getInt(cursor, left ? EXPRESSION_LEFTFROM : EXPRESSION_RIGHTFROM);
        Integer to = getInt(cursor, left ? EXPRESSION_LEFTTO : EXPRESSION_RIGHTTO);
        return literal != null
                ? new BuoyLiteralOperand(literal)
                : new BuoyFunctionOperand(BuoyMetric.valueOf(metric), BuoyFunction.valueOf(aggregateFunction), from, to);
    }

}
