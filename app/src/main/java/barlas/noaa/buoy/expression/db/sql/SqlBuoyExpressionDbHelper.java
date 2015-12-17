package barlas.noaa.buoy.expression.db.sql;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class SqlBuoyExpressionDbHelper extends SQLiteOpenHelper {

    public SqlBuoyExpressionDbHelper(Context context) {
        super(context, "buoyexpressions", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("create table buoyexpressions (" +
                "id integer primary key autoincrement," +
                "name text not null," +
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
                "rightliteral real" +
                ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // nothing for now...
    }

}
