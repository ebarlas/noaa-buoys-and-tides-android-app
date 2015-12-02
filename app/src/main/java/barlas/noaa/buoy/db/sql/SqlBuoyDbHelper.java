package barlas.noaa.buoy.db.sql;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class SqlBuoyDbHelper extends SQLiteOpenHelper {

    public SqlBuoyDbHelper(Context context) {
        super(context, "buoyobservations", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("create table buoyobservations (" +
                "buoy text not null," +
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
                "primary key (buoy, time)" +
                ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // nothing for now...
    }

}
