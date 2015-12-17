package barlas.noaa.buoy.expression.db;

import android.support.annotation.MainThread;
import android.support.annotation.NonNull;
import android.support.annotation.Size;
import android.support.annotation.WorkerThread;

import java.util.List;

import barlas.noaa.buoy.expression.BuoyExpression;
import barlas.noaa.function.Consumer;

public interface BuoyExpressionDb {

    /**
     * Get all expression names.
     */
    @NonNull
    @WorkerThread
    List<String> getNames();

    /**
     * Get buoy expressions by name.
     */
    @NonNull
    @WorkerThread
    List<BuoyExpression> getExpressions(@NonNull String name);

    /**
     * Get all expression names with name callback.
     */
    @MainThread
    void getNames(@NonNull Consumer<List<String>> callback);

    /**
     * Get buoy expressions by name with callback.
     */
    @MainThread
    void getExpressions(@NonNull String name, @NonNull Consumer<List<BuoyExpression>> callback);

    /**
     * Set expressions by name.
     */
    @WorkerThread
    void setExpressions(@NonNull String name, @NonNull @Size(min = 1) List<BuoyExpression> expressions);

    /**
     * Rename expressions.
     */
    @WorkerThread
    void renameExpressions(@NonNull String oldName, @NonNull String newName);

    /**
     * Set expressions by name asynchronously with callback.
     */
    @MainThread
    void setExpressions(@NonNull String name, @NonNull @Size(min = 1) List<BuoyExpression> expressions, @NonNull Runnable callback);

    /**
     * Rename expressions asynchronously with callback.
     */
    @MainThread
    void renameExpressions(@NonNull String oldName, @NonNull String newName, @NonNull Runnable callback);

}
