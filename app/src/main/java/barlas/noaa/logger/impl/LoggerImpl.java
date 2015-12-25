package barlas.noaa.logger.impl;

import android.content.Context;
import android.content.SharedPreferences;
import android.support.annotation.NonNull;
import android.support.annotation.Size;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

import barlas.noaa.logger.Logger;

public class LoggerImpl implements Logger {

    /**
     * Preference bundle name.
     */
    private static final String PREFERENCES_NAME = "barlas.noaa.LoggerImpl";

    /**
     * Preference key name.
     */
    private static final String KEY_NAME = "messages";

    private static final String LEVEL_DEBUG = "DEBUG";
    private static final String LEVEL_INFO = "INFO";
    private static final String LEVEL_WARN = "WARN";
    private static final String LEVEL_ERROR = "ERROR";

    private static final String LOG_TAG = "Logger";
    private static final String LOG_FORMAT = "[%1$tY-%1$tm-%1$td %1$tH:%1$tM:%1$tS.%1$tL] <%2$s> %3$s: %4$s";

    @NonNull
    private final Context context;

    @NonNull
    private final LinkedList<String> messages;

    @Size(min = 1)
    private final int capacity;

    public LoggerImpl(@NonNull Context context, @Size(min = 1) int capacity) {
        this.context = context;
        this.capacity = capacity;

        messages = new LinkedList<>();

        SharedPreferences preferences = preferences();

        Set<String> set = preferences.getStringSet(KEY_NAME, null);
        if (set != null) {
            List<String> sorted = new ArrayList<>(set);
            Collections.sort(sorted);
            messages.addAll(sorted);
        }

        removeExcessMessages();
    }

    @Override
    public void debug(@NonNull String message) {
        add(LEVEL_DEBUG, message);
    }

    @Override
    public void info(@NonNull String message) {
        add(LEVEL_INFO, message);
    }

    @Override
    public void warn(@NonNull String message) {
        add(LEVEL_WARN, message);
    }

    @Override
    public void error(@NonNull String message) {
        add(LEVEL_ERROR, message);
    }

    @Override
    public void error(@NonNull String message, @NonNull Throwable t) {
        add(LEVEL_ERROR, format(message, t));
    }

    @NonNull
    @Override
    public synchronized List<String> logs() {
        return new ArrayList<>(messages);
    }

    private synchronized void add(String level, String message) {
        String formatted = String.format(LOG_FORMAT, new Date(), Thread.currentThread().getName(), level, message);
        Log.i(LOG_TAG, formatted);
        messages.add(formatted);
        removeExcessMessages();
        SharedPreferences.Editor editor = editor();
        editor.putStringSet(KEY_NAME, new HashSet<>(messages));
        editor.apply();
    }

    private void removeExcessMessages() {
        while (messages.size() > capacity) {
            messages.removeFirst();
        }
    }

    private SharedPreferences.Editor editor() {
        return preferences().edit();
    }

    private SharedPreferences preferences() {
        return context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
    }

    private static String format(String message, Throwable t) {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        PrintStream printStream = new PrintStream(outputStream);
        t.printStackTrace(printStream);
        return message + "\n" + outputStream.toString();
    }

}
