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

    private static final String SQL_INSERT = "insert into tidestations (id, enabled) values ('%s', 0)";
    private static final String SQL_DELETE_STATIONS = "delete from tidestations where id not in (%s)";
    private static final String SQL_DELETE_TIDES = "delete from tides where stationid not in (%s)";
    private static final String SQL_DELETE_MEMBERS = "delete from tiderulemembers where stationid not in (%s)";

    public SqlTideDbHelper(Context context) {
        super(context, "tides", null, 16);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("create table tidestations (" +
                "id text primary key," +
                "enabled integer not null" +
                ")");

        db.execSQL("create table tides (" +
                "stationid text not null," +
                "time integer not null," +
                "level real not null," +
                "high integer not null," +
                "primary key (stationid, time)," +
                "foreign key (stationid) references tidestations (id) on delete cascade" +
                ")");

        db.execSQL("create table tiderules (" +
                "id integer primary key autoincrement," +
                "name text unique not null," +
                "enabled integer not null," +
                "hightide integer not null," +
                "lowtide integer not null," +
                "sound text" +
                ")");

        db.execSQL("create index idx_tiderules_name on tiderules (name asc)");

        db.execSQL("create table tiderulemembers (" +
                "ruleid integer not null," +
                "stationid text not null," +
                "primary key (ruleid, stationid)," +
                "foreign key (ruleid) references tiderules (id) on delete cascade," +
                "foreign key (stationid) references tidestations (id) on delete cascade" +
                ")");

        db.execSQL("create index idx_tiderulemembers_stationid on tiderulemembers (stationid asc)");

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

        // remove defunct stations
        String csv = TextUtils.join(", ", stationIds);
        db.execSQL(String.format(SQL_DELETE_STATIONS, csv));
        db.execSQL(String.format(SQL_DELETE_TIDES, csv));
        db.execSQL(String.format(SQL_DELETE_MEMBERS, csv));

        // insert new stations
        for (TideStation station : stations) {
            try {
                db.execSQL(String.format(SQL_INSERT, station.getId()));
            } catch (SQLiteConstraintException ignore) {}
        }
    }

}
