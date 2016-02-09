package barlas.noaa.android.activity;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.support.v7.app.AlertDialog;
import android.support.v7.app.AppCompatActivity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import barlas.noaa.R;
import barlas.noaa.buoy.BuoyExpression;
import barlas.noaa.buoy.BuoyFunction;
import barlas.noaa.buoy.BuoyFunctionOperand;
import barlas.noaa.buoy.BuoyLiteralOperand;
import barlas.noaa.buoy.BuoyMetric;
import barlas.noaa.buoy.BuoyOperand;
import barlas.noaa.buoy.BuoyOperator;

public class BuoyConditionActivity extends AppCompatActivity {

    private static final String EXTRA_EXPRESSION = "expression";

    private static final String EXTRA_METRIC = "metric";
    private static final String EXTRA_OPERATOR = "operator";
    private static final String EXTRA_FUNCTION = "function";
    private static final String EXTRA_VALUE = "value";

    private static final int MIN_OBS = 1;
    private static final int MAX_OBS = 20;

    private static final int[][] RANGES = {
            {1, 50},
            {0, 360},
            {1, 30},
            {1, 30},
            {1, 50},
            {1, 50},
            {0, 360},
            {0, 100},
            {0, 100}
    };

    private static final String[] OPERATION = {
            "Less than",
            "Less than or equal to",
            "Greater than",
            "Greater than or equal to",
            "Equals"
    };

    private static final String[] AGGREGATION = {
            "Minimum of previous",
            "Maximum of previous",
            "Average of previous",
    };

    private static final String LITERAL = "Exact value";

    private static final String[] AGGREGATION_DISPLAY = {AGGREGATION[0], AGGREGATION[1], AGGREGATION[2], LITERAL};

    private BuoyMetric metric;
    private BuoyOperator operator;
    private BuoyFunction function;
    private int value;

    TextView metricTextView;
    TextView operationTextView;
    TextView aggregationTextView;
    TextView valueTextView;
    LinearLayout metricLayout;
    LinearLayout operationLayout;
    LinearLayout aggregationLayout;
    LinearLayout valueLayout;

    @Override
    @SuppressWarnings("unchecked")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_buoy_condition);

        metricTextView = (TextView) findViewById(R.id.txt_metric);
        operationTextView = (TextView) findViewById(R.id.txt_operation);
        aggregationTextView = (TextView) findViewById(R.id.txt_aggregation);
        valueTextView = (TextView) findViewById(R.id.txt_value);
        metricLayout = (LinearLayout) findViewById(R.id.layout_metric);
        operationLayout = (LinearLayout) findViewById(R.id.layout_operation);
        aggregationLayout = (LinearLayout) findViewById(R.id.layout_aggregation);
        valueLayout = (LinearLayout) findViewById(R.id.layout_value);

        BuoyExpression expression = (BuoyExpression) getIntent().getSerializableExtra(EXTRA_EXPRESSION);

        if (savedInstanceState != null) {
            initFromBundle(savedInstanceState);
        } else if (expression != null) {
            initFromExpression(expression);
        } else {
            metric = BuoyMetric.WAVE_HEIGHT;
            operator = BuoyOperator.GREATER_THAN;
            function = null;
        }

        syncViewsFromState();

        metricLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final DialogClickListener listener = new DialogClickListener(metric.ordinal());

                String[] metrics = new String[BuoyMetric.values().length];
                for (int i=0; i<metrics.length; i++) {
                    metrics[i] = BuoyMetric.values()[i].label();
                }

                new AlertDialog.Builder(BuoyConditionActivity.this)
                        .setTitle("Select Metric")
                        .setSingleChoiceItems(metrics, listener.selected, listener)
                        .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int id) {
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        metric = BuoyMetric.values()[listener.selected];
                                        correctValue();
                                        syncViewsFromState();
                                    }
                                });
                            }
                        })
                        .setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int id) {
                            }
                        })
                        .create()
                        .show();
            }
        });

        operationLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final DialogClickListener listener = new DialogClickListener(operator.ordinal());

                new AlertDialog.Builder(BuoyConditionActivity.this)
                        .setTitle("Select Comparison")
                        .setSingleChoiceItems(OPERATION, listener.selected, listener)
                        .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int id) {
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        operator = BuoyOperator.values()[listener.selected];
                                        syncViewsFromState();
                                    }
                                });
                            }
                        })
                        .setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int id) {
                            }
                        })
                        .create()
                        .show();
            }
        });

        aggregationLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int selected = function != null ? function.ordinal() : AGGREGATION_DISPLAY.length - 1;
                final DialogClickListener listener = new DialogClickListener(selected);

                new AlertDialog.Builder(BuoyConditionActivity.this)
                        .setTitle("Select Aggregation")
                        .setSingleChoiceItems(AGGREGATION_DISPLAY, selected, listener)
                        .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int id) {
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        function = listener.selected < BuoyFunction.values().length
                                                ? BuoyFunction.values()[listener.selected]
                                                : null;
                                        correctValue();
                                        syncViewsFromState();
                                    }
                                });
                            }
                        })
                        .setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int id) {
                            }
                        })
                        .create()
                        .show();
            }
        });

        valueLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showNumberPicker();
            }
        });

        getSupportActionBar().setDisplayShowTitleEnabled(true);
        getSupportActionBar().setDisplayShowHomeEnabled(true);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setHomeAsUpIndicator(R.drawable.ic_clear_white_24dp);
        getSupportActionBar().setTitle("Condition Editor");
    }

    void correctValue() {
        if (function != null) {
            value = value < MIN_OBS ? MIN_OBS : (value > MAX_OBS ? MAX_OBS : value);
        } else {
            int[] range = RANGES[metric.ordinal()];
            value = value < range[0] ? range[0] : (value > range[1] ? range[1] : value);
        }
    }

    void showNumberPicker() {
        if (function != null) {
            showNumberPicker("Select Number of Observations", "obs.", MIN_OBS, MAX_OBS);
        } else {
            int[] range = RANGES[metric.ordinal()];
            showNumberPicker("Select " + metric.title(), metric.unit(), range[0], range[1]);
        }
    }

    void showNumberPicker(String title, String unit, final int min, int max) {
        int current = value > max ? max : (value < min ? min : value);

        View view = getLayoutInflater().inflate(R.layout.dialog_literal, null);

        final TextView seekText = (TextView) view.findViewById(R.id.txt_units);
        TextView labelText = (TextView) view.findViewById(R.id.txt_label);
        final SeekBar seekBar = (SeekBar) view.findViewById(R.id.seekbar);
        seekBar.setMax(max - min);
        seekBar.setProgress(current - min);

        seekText.setText("" + current);
        labelText.setText(unit);

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int val = seekBar.getProgress() + min;
                seekText.setText("" + val);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {

            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                int val = seekBar.getProgress() + min;
                seekText.setText("" + val);
            }
        });

        new AlertDialog.Builder(BuoyConditionActivity.this)
                .setTitle(title)
                .setView(view)
                .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int id) {
                        value = min + seekBar.getProgress();
                        syncViewsFromState();
                    }
                })
                .setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int id) {
                    }
                })
                .create()
                .show();
    }

    class DialogClickListener implements DialogInterface.OnClickListener {
        int selected;

        DialogClickListener(int selected) {
            this.selected = selected;
        }

        @Override
        public void onClick(DialogInterface dialog, int which) {
            selected = which;
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        flushToBundle(outState);
    }

    private void initFromBundle(Bundle bundle) {
        metric = (BuoyMetric) bundle.getSerializable(EXTRA_METRIC);
        operator = (BuoyOperator) bundle.getSerializable(EXTRA_OPERATOR);
        function = (BuoyFunction) bundle.getSerializable(EXTRA_FUNCTION);
        value = bundle.getInt(EXTRA_VALUE);
    }

    private void flushToBundle(Bundle bundle) {
        bundle.putSerializable(EXTRA_METRIC, metric);
        bundle.putSerializable(EXTRA_OPERATOR, operator);
        bundle.putSerializable(EXTRA_FUNCTION, function);
        bundle.putInt(EXTRA_VALUE, value);
    }

    private void initFromExpression(BuoyExpression expression) {
        metric = ((BuoyFunctionOperand) expression.getLeft()).getMetric();
        operator = expression.getOperator();
        if (expression.getRight() instanceof BuoyFunctionOperand) {
            BuoyFunctionOperand right = (BuoyFunctionOperand) expression.getRight();
            function = right.getFunction();
            value = right.getFrom() - right.getTo();
        } else {
            BuoyLiteralOperand right = (BuoyLiteralOperand) expression.getRight();
            function = null;
            value = (int)right.getLiteral();
        }
    }

    private void syncViewsFromState() {
        correctValue();
        metricTextView.setText(metric.label());
        operationTextView.setText(OPERATION[operator.ordinal()]);
        aggregationTextView.setText(function != null ? AGGREGATION[function.ordinal()] : LITERAL);
        if (function != null) {
            valueTextView.setText(value + " observations");
        } else {
            valueTextView.setText(value + " " + metric.unit());
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_dialog, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.save) {
            BuoyOperand right;
            if (function != null) {
                right = new BuoyFunctionOperand(metric, function, 1 + (int) value, 1);
            } else {
                right = new BuoyLiteralOperand(value);
            }

            BuoyExpression expression = new BuoyExpression(operator, new BuoyFunctionOperand(metric, BuoyFunction.MAX, 1, 0), right);
            Intent returnIntent = new Intent();
            returnIntent.putExtra(EXTRA_EXPRESSION, expression);
            setResult(Activity.RESULT_OK, returnIntent);
            finish();
            return true;
        }

        if (item.getItemId() == android.R.id.home) {
            Intent returnIntent = new Intent();
            setResult(Activity.RESULT_CANCELED, returnIntent);
            finish();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

}
