package barlas.noaa.tide.db.sql;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;

import barlas.noaa.tide.TideStation;
import barlas.noaa.tide.TideStations;

public class SqlTideDbHelper extends SQLiteOpenHelper {

    private static final String SQL_INSERT = "insert into tidestations (id, enabled, alerthigh, alertlow) values ('%s', 0, 0, 0)";
    private static final String SQL_DELETE = "delete from tidestations where id not in (%s)";

    public SqlTideDbHelper(Context context) {
        super(context, "tides", null, 3);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("create table tidestations (" +
                "id text primary key," +
                "enabled integer not null," +
                "alerthigh integer not null," +
                "alertlow integer not null" +
                ")");

        db.execSQL("create table tides (" +
                "stationid text not null," +
                "time integer not null," +
                "level real not null," +
                "high integer not null," +
                "primary key (stationid, time)," +
                "foreign key (stationid) references tidestations (id) on delete cascade" +
                ")");

        updateTideStations(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        updateTideStations(db);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);

        if (!db.isReadOnly()) {
            db.execSQL("PRAGMA foreign_keys=ON;");
        }
    }

    private void updateTideStations(SQLiteDatabase db) {
        List<TideStation> stations = TideStations.getTideStations();

        List<String> stationIds = new ArrayList<>();
        for (TideStation station : stations) {
            stationIds.add("'" + station.getId() + "'");
        }

        // remove defunct buoys
        db.execSQL(String.format(SQL_DELETE, TextUtils.join(", ", stationIds)));

        // insert new buoys
        for (TideStation station : stations) {
            try {
                db.execSQL(String.format(SQL_INSERT, station.getId()));
            } catch (SQLiteConstraintException ignore) {}
        }
    }

}
