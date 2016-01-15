package barlas.noaa.tide.db.sql;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import barlas.noaa.sql.SqlDbSupport;
import barlas.noaa.tide.Tide;
import barlas.noaa.tide.db.InvalidTideStationIdException;
import barlas.noaa.tide.db.TideConfiguration;
import barlas.noaa.tide.db.TideDb;

public class SqlTideDb extends SqlDbSupport implements TideDb {

    private static final String TABLE_TIDESTATIONS = "tidestations";
    private static final String TABLE_TIDES = "tides";

    private static final String STATION_ID = "id";
    private static final String STATION_ENABLED = "enabled";
    private static final String STATION_ALERTHIGH = "alerthigh";
    private static final String STATION_ALERTLOW = "alertlow";

    private static final String TIDE_STATIONID = "stationid";
    private static final String TIDE_HIGH = "high";
    private static final String TIDE_LEVEL = "level";
    private static final String TIDE_TIME = "time";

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
                STATION_ENABLED,
                STATION_ALERTHIGH,
                STATION_ALERTLOW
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
                STATION_ENABLED,
                STATION_ALERTHIGH,
                STATION_ALERTLOW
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
                STATION_ENABLED,
                STATION_ALERTHIGH,
                STATION_ALERTLOW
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
        values.put(STATION_ALERTHIGH, configuration.isAlertHigh() ? 1 : 0);
        values.put(STATION_ALERTLOW, configuration.isAlertLow() ? 1 : 0);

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

        Cursor cursor = db.query (TABLE_TIDES,
                projection,
                TIDE_STATIONID + " = ? and " + TIDE_TIME + " >= ? and " + TIDE_TIME + " <= ?",
                new String[] {stationId, Long.toString(from), Long.toString(to)},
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
                "1");

        return cursor.moveToFirst() ? assemble(cursor) : null;
    }

    @Nullable
    @Override
    public Tide getPreviousTide(@NonNull String stationId, long time) {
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
                "1");

        return cursor.moveToFirst() ? assemble(cursor) : null;
    }

    private Tide assemble(Cursor cursor) {
        return new Tide(getLong(cursor, TIDE_TIME), getDouble(cursor, TIDE_LEVEL), getBoolean(cursor, TIDE_HIGH));
    }

    private static TideConfiguration assembleConfiguration(Cursor cursor) {
        return new TideConfiguration(
                getString(cursor, STATION_ID),
                getBoolean(cursor, STATION_ENABLED),
                getBoolean(cursor, STATION_ALERTHIGH),
                getBoolean(cursor, STATION_ALERTLOW));
    }
}
