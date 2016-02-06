package barlas.noaa.settings.impl;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;
import java.util.Date;

import barlas.noaa.settings.SettingsManager;

public class SettingsManagerImpl implements SettingsManager {

    private static final String PREFERENCES_NAME = "barlas.noaa.settings";

    private static final String KEY_SILENT = "silent";
    private static final String KEY_SILENT_AFTER_HOUR = "silentafterhour";
    private static final String KEY_SILENT_AFTER_MINUTE = "silentafterminute";
    private static final String KEY_SILENT_BEFORE_HOUR = "silentbeforehour";
    private static final String KEY_SILENT_BEFORE_MINUTE = "silenbeforerminute";

    private final Context context;

    public SettingsManagerImpl(Context context) {
        this.context = context;
    }

    @Override
    public void setSilentAfterHours(boolean silent) {
        save(silent);
    }

    @Override
    public void setSilentAfter(int hour, int minute) {
        save(hour, minute, false);
    }

    @Override
    public void setSilentBefore(int hour, int minute) {
        save(hour, minute, true);
    }

    @Override
    public boolean isSilentAfterHours() {
        return preferences().getBoolean(KEY_SILENT, false);
    }

    @Override
    public boolean isSilentAfterHours(long time) {
        Calendar c = Calendar.getInstance();
        c.setTime(new Date(time));
        int hour = c.get(Calendar.HOUR_OF_DAY);
        int minute = c.get(Calendar.MINUTE);
        int silentAfterHour = getSilentAfterHour();
        int silentAfterMinute = getSilentAfterMinute();
        int silentBeforeHour = getSilentBeforeHour();
        int silentBeforeMinute = getSilentBeforeMinute();
        boolean silentAfterHours = isSilentAfterHours();

        return silentAfterHours
                && ((hour > silentAfterHour || (hour == silentAfterHour && minute > silentAfterMinute))
                || (hour < silentBeforeHour || (hour == silentBeforeHour && minute < silentBeforeMinute)));
    }

    @Override
    public int getSilentAfterHour() {
        return preferences().getInt(KEY_SILENT_AFTER_HOUR, 22);
    }

    @Override
    public int getSilentAfterMinute() {
        return preferences().getInt(KEY_SILENT_AFTER_MINUTE, 0);
    }

    @Override
    public int getSilentBeforeHour() {
        return preferences().getInt(KEY_SILENT_BEFORE_HOUR, 8);
    }

    @Override
    public int getSilentBeforeMinute() {
        return preferences().getInt(KEY_SILENT_BEFORE_MINUTE, 0);
    }

    private void save(int hour, int minute, boolean before) {
        SharedPreferences.Editor editor = editor();
        editor.putInt(before ? KEY_SILENT_BEFORE_HOUR : KEY_SILENT_AFTER_HOUR, hour);
        editor.putInt(before ? KEY_SILENT_BEFORE_MINUTE : KEY_SILENT_AFTER_MINUTE, minute);
        editor.apply();
    }

    private void save(boolean silent) {
        SharedPreferences.Editor editor = editor();
        editor.putBoolean(KEY_SILENT, silent);
        editor.apply();
    }

    private SharedPreferences.Editor editor() {
        return preferences().edit();
    }

    private SharedPreferences preferences() {
        return context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
    }
}
