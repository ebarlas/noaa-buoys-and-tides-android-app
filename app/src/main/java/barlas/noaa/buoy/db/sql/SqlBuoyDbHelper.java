package barlas.noaa.buoy.db.sql;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;

import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.Buoys;

public class SqlBuoyDbHelper extends SQLiteOpenHelper {

    private static final String SQL_INSERT = "insert into buoys (id, enabled) values ('%s', 0)";
    private static final String SQL_DELETE_BUOYS = "delete from buoys where id not in (%s)";
    private static final String SQL_DELETE_OBS = "delete from buoyobservations where buoyid not in (%s)";
    private static final String SQL_DELETE_MEMBERS = "delete from buoyrulemembers where buoyid not in (%s)";

    public SqlBuoyDbHelper(Context context) {
        super(context, "buoys", null, 30);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("create table buoys (" +
                "id text primary key," +
                "enabled integer not null" +
                ")");

        db.execSQL("create table buoyobservations (" +
                "buoyid text not null," +
                "time integer not null," +
                "winddirection integer," +
                "windspeed real," +
                "windgustspeed real," +
                "waveheight real," +
                "wavedirection integer," +
                "dominantperiod real," +
                "averageperiod real," +
                "airtemperature real," +
                "watertemperature real," +
                "primary key (buoyid, time desc)," +
                "foreign key (buoyid) references buoys (id) on delete cascade" +
                ")");

        db.execSQL("create table buoyrules (" +
                "id integer primary key autoincrement," +
                "name text unique not null," +
                "enabled integer not null," +
                "sound text" +
                ")");

        db.execSQL("create index idx_buoyrules_name on buoyrules (name asc)");

        db.execSQL("create table buoyexpressions (" +
                "id integer primary key autoincrement," +
                "ruleid integer not null," +
                "operator text not null," +
                "leftmetric text," +
                "leftfunction text," +
                "leftfrom integer," +
                "leftto integer," +
                "leftliteral real," +
                "rightmetric text," +
                "rightfunction text," +
                "rightfrom integer," +
                "rightto integer," +
                "rightliteral real," +
                "foreign key (ruleid) references buoyrules (id) on delete cascade" +
                ")");

        db.execSQL("create index idx_buoyexpressions_ruleid on buoyexpressions (ruleid asc)");

        db.execSQL("create table buoyrulemembers (" +
                "ruleid integer not null," +
                "buoyid text not null," +
                "primary key (ruleid, buoyid)," +
                "foreign key (ruleid) references buoyrules (id) on delete cascade," +
                "foreign key (buoyid) references buoys (id) on delete cascade" +
                ")");

        db.execSQL("create index idx_buoyrulemembers_buoyid on buoyrulemembers (buoyid asc)");

        updateBuoys(db);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);

        if (!db.isReadOnly()) {
            db.execSQL("PRAGMA foreign_keys=ON;");
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        updateBuoys(db);
    }

    private void updateBuoys(SQLiteDatabase db) {
        db.execSQL("PRAGMA foreign_keys=ON;");

        List<Buoy> buoys = Buoys.getBuoys();

        List<String> buoyIds = new ArrayList<>();
        for (Buoy buoy : buoys) {
            buoyIds.add("'" + buoy.getId() + "'");
        }

        // remove defunct buoys
        String csv = TextUtils.join(", ", buoyIds);
        db.execSQL(String.format(SQL_DELETE_BUOYS, csv));
        db.execSQL(String.format(SQL_DELETE_OBS, csv));
        db.execSQL(String.format(SQL_DELETE_MEMBERS, csv));

        // insert new buoys
        for (Buoy buoy : buoys) {
            try {
                db.execSQL(String.format(SQL_INSERT, buoy.getId()));
            } catch (SQLiteConstraintException ignore) {}
        }
    }

}
