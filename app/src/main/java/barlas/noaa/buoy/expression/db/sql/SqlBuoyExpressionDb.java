package barlas.noaa.buoy.expression.db.sql;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.support.annotation.NonNull;
import android.support.annotation.Size;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import barlas.noaa.buoy.BuoyMetric;
import barlas.noaa.buoy.expression.BuoyFunction;
import barlas.noaa.buoy.expression.BuoyFunctionOperand;
import barlas.noaa.buoy.expression.BuoyExpression;
import barlas.noaa.buoy.expression.BuoyLiteralOperand;
import barlas.noaa.buoy.expression.BuoyOperand;
import barlas.noaa.buoy.expression.BuoyOperator;
import barlas.noaa.buoy.expression.db.BuoyExpressionDb;
import barlas.noaa.function.Consumer;

public class SqlBuoyExpressionDb implements BuoyExpressionDb {

    private final SqlBuoyExpressionDbHelper dbHelper;

    /**
     * Single-thread executor service, for servicing async query methods.
     */
    private final ExecutorService executor;

    public SqlBuoyExpressionDb(SqlBuoyExpressionDbHelper dbHelper) {
        this.dbHelper = dbHelper;
        executor = Executors.newSingleThreadExecutor();
    }

    @NonNull
    @Override
    public List<String> getNames() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] projection = {"name"};

        Cursor cursor = db.query("buoyexpressions", projection, null, null, null, null, null);

        List<String> names = new ArrayList<>();
        while (cursor.moveToNext()) {
            names.add(getString(cursor, "name"));
        }

        return names;
    }

    @NonNull
    @Override
    public List<BuoyExpression> getExpressions(@NonNull String name) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] projection = {
                "name",
                "operator",
                "leftmetric",
                "leftfunction",
                "leftfrom",
                "leftto",
                "leftliteral",
                "rightmetric",
                "rightfunction",
                "rightfrom",
                "rightto",
                "rightliteral"
        };

        Cursor cursor = db.query("buoyexpressions", projection, "name = ?", new String[]{name}, null, null, null);

        List<BuoyExpression> expressions = new ArrayList<>();
        while (cursor.moveToNext()) {
            expressions.add(assemble(cursor));
        }

        return expressions;
    }

    @Override
    public void getNames(@NonNull final Consumer<List<String>> callback) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                callback.accept(getNames());
            }
        });
    }

    @Override
    public void getExpressions(@NonNull final String name, @NonNull final Consumer<List<BuoyExpression>> callback) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                callback.accept(getExpressions(name));
            }
        });
    }

    @Override
    public void setExpressions(@NonNull String name, @NonNull @Size(min = 1) List<BuoyExpression> expressions) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        db.beginTransaction();
        try {
            db.delete("buoyexpressions", "name = ?", new String[]{name});

            for (BuoyExpression expression : expressions) {
                ContentValues values = new ContentValues();
                values.put("name", name);
                values.put("operator", expression.getOperator().name());
                serialize(true, expression.getLeft(), values);
                serialize(false, expression.getRight(), values);
                db.insert("buoyexpressions", null, values);
            }

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    @Override
    public void renameExpressions(@NonNull String oldName, @NonNull String newName) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put("name", newName);
            db.update("buoyexpressions", values, "name = ?", new String[]{oldName});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    @Override
    public void setExpressions(@NonNull final String name, @NonNull @Size(min = 1) final List<BuoyExpression> expressions, @NonNull final Runnable callback) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                setExpressions(name, expressions);
                callback.run();
            }
        });
    }

    @Override
    public void renameExpressions(@NonNull final String oldName, @NonNull final String newName, @NonNull final Runnable callback) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                renameExpressions(oldName, newName);
                callback.run();
            }
        });
    }

    private void serialize(boolean left, BuoyOperand operand, ContentValues values) {
        String prefix = left ? "left" : "right";
        if (operand instanceof BuoyLiteralOperand) {
            BuoyLiteralOperand literal = (BuoyLiteralOperand) operand;
            values.put(prefix + "literal", literal.getLiteral());
        }
        if (operand instanceof BuoyFunctionOperand) {
            BuoyFunctionOperand function = (BuoyFunctionOperand) operand;
            values.put(prefix + "metric", function.getMetric().name());
            values.put(prefix + "function", function.getFunction().name());
            values.put(prefix + "from", function.getFrom());
            values.put(prefix + "to", function.getTo());
        }
    }

    private BuoyExpression assemble(Cursor cursor) {
        String operator = getString(cursor, "operator");
        BuoyOperand left = assemble(true, cursor);
        BuoyOperand right = assemble(false, cursor);
        return new BuoyExpression(BuoyOperator.valueOf(operator), left, right);
    }

    private BuoyOperand assemble(boolean left, Cursor cursor) {
        String prefix = left ? "left" : "right";
        Double literal = getDouble(cursor, prefix + "literal");
        String aggregateFunction = getString(cursor, prefix + "function");
        String metric = getString(cursor, prefix + "metric");
        Integer from = getInt(cursor, prefix + "from");
        Integer to = getInt(cursor, prefix + "to");
        return literal != null
                ? new BuoyLiteralOperand(literal)
                : new BuoyFunctionOperand(BuoyMetric.valueOf(metric), BuoyFunction.valueOf(aggregateFunction), from, to);
    }

    private Integer getInt(Cursor cursor, String name) {
        int index = cursor.getColumnIndexOrThrow(name);
        return cursor.isNull(index) ? null : cursor.getInt(index);
    }

    private Double getDouble(Cursor cursor, String name) {
        int index = cursor.getColumnIndexOrThrow(name);
        return cursor.isNull(index) ? null : cursor.getDouble(index);
    }

    private String getString(Cursor cursor, String name) {
        int index = cursor.getColumnIndexOrThrow(name);
        return cursor.isNull(index) ? null : cursor.getString(index);
    }
}
