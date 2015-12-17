package barlas.noaa.buoy.db.sql;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.annotation.Size;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyCallback;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.db.BuoyDb;

public class SqlBuoyDb implements BuoyDb {

    private final SqlBuoyDbHelper dbHelper;

    /**
     * Single-thread executor service, for servicing async query methods.
     */
    private final ExecutorService executor;

    public SqlBuoyDb(SqlBuoyDbHelper dbHelper) {
        this.dbHelper = dbHelper;
        executor = Executors.newSingleThreadExecutor();
    }

    @Override
    public void set(@NonNull Buoy buoy, @NonNull List<BuoyObservation> observations) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        db.beginTransaction();
        try {
            db.delete("buoyobservations", "buoy = ?", new String[]{buoy.getId()});

            for (BuoyObservation observation : observations) {
                ContentValues values = new ContentValues();
                values.put("buoy", buoy.getId());
                values.put("time", observation.getTime());
                values.put("winddirection", observation.getWindDirection());
                values.put("windspeed", observation.getWindSpeed());
                values.put("windgustspeed", observation.getWindGustSpeed());
                values.put("waveheight", observation.getWaveHeight());
                values.put("wavedirection", observation.getWaveDirection());
                values.put("dominantperiod", observation.getDominantPeriod());
                values.put("averageperiod", observation.getAveragePeriod());
                values.put("airtemperature", observation.getAirTemperature());
                values.put("watertemperature", observation.getWaterTemperature());

                db.insert("buoyobservations", null, values);
            }

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    @Override
    @Nullable
    public BuoyObservation getMostRecent(@NonNull Buoy buoy) {
        List<BuoyObservation> list = getMostRecent(buoy, 1);
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    @NonNull
    public List<BuoyObservation> getMostRecent(@NonNull Buoy buoy, @Size(min = 1) int count) {
        return get("buoy = ?", new String[]{buoy.getId()}, "" + count);
    }

    @Override
    @NonNull
    public List<BuoyObservation> getSince(@NonNull Buoy buoy, long time) {
        return get("buoy = ? and time > ?", new String[]{buoy.getId(), "" + time}, null);
    }

    @Override
    public void getSince(@NonNull final Buoy buoy, final long time, @NonNull final BuoyCallback callback) {
        executor.execute(new Runnable() {
            public void run() {
                callback.accept(buoy, getSince(buoy, time));
            }
        });
    }

    @Override
    public void getMostRecent(@NonNull final Buoy buoy, @Size(min = 1) final int count, @NonNull final BuoyCallback callback) {
        executor.execute(new Runnable() {
            public void run() {
                callback.accept(buoy, getMostRecent(buoy, count));
            }
        });
    }

    private List<BuoyObservation> get(String selection, String[] selectionArgs, String limit) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] projection = {
                "time",
                "winddirection",
                "windspeed",
                "windgustspeed",
                "waveheight",
                "wavedirection",
                "dominantperiod",
                "averageperiod",
                "airtemperature",
                "watertemperature"
        };

        Cursor cursor = db.query("buoyobservations", projection, selection, selectionArgs, null, null, "time desc", limit);

        List<BuoyObservation> list = new ArrayList<>();

        if (cursor.moveToFirst()) {
            list.add(assemble(cursor));
        }

        while (cursor.moveToNext()) {
            list.add(assemble(cursor));
        }

        return list;
    }

    private BuoyObservation assemble(Cursor cursor) {
        BuoyObservation observation = new BuoyObservation();
        observation.setTime(getLong(cursor, "time"));
        observation.setWindDirection(getInt(cursor, "winddirection"));
        observation.setWaveDirection(getInt(cursor, "wavedirection"));
        observation.setDominantPeriod(getDouble(cursor, "dominantperiod"));
        observation.setAveragePeriod(getDouble(cursor, "averageperiod"));
        observation.setWindSpeed(getDouble(cursor, "windspeed"));
        observation.setWindGustSpeed(getDouble(cursor, "windgustspeed"));
        observation.setWaveHeight(getDouble(cursor, "waveheight"));
        observation.setAirTemperature(getDouble(cursor, "airtemperature"));
        observation.setWaterTemperature(getDouble(cursor, "watertemperature"));
        return observation;
    }

    private Long getLong(Cursor cursor, String name) {
        int index = cursor.getColumnIndexOrThrow(name);
        return cursor.isNull(index) ? null : cursor.getLong(index);
    }

    private Integer getInt(Cursor cursor, String name) {
        int index = cursor.getColumnIndexOrThrow(name);
        return cursor.isNull(index) ? null : cursor.getInt(index);
    }

    private Double getDouble(Cursor cursor, String name) {
        int index = cursor.getColumnIndexOrThrow(name);
        return cursor.isNull(index) ? null : cursor.getDouble(index);
    }

}
