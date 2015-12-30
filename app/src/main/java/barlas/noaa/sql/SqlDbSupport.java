package barlas.noaa.sql;

import android.database.Cursor;

public class SqlDbSupport {

    public static String getString(Cursor cursor, String name) {
        int index = cursor.getColumnIndexOrThrow(name);
        return cursor.isNull(index) ? null : cursor.getString(index);
    }

    public static Long getLong(Cursor cursor, String name) {
        int index = cursor.getColumnIndexOrThrow(name);
        return cursor.isNull(index) ? null : cursor.getLong(index);
    }

    public static Integer getInt(Cursor cursor, String name) {
        int index = cursor.getColumnIndexOrThrow(name);
        return cursor.isNull(index) ? null : cursor.getInt(index);
    }

    public static Double getDouble(Cursor cursor, String name) {
        int index = cursor.getColumnIndexOrThrow(name);
        return cursor.isNull(index) ? null : cursor.getDouble(index);
    }

    public static Boolean getBoolean(Cursor cursor, String name) {
        Integer value = getInt(cursor, name);
        return value == null ? null : value != 0;
    }

}
