package barlas.noaa.android.activity;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.support.design.widget.TextInputLayout;
import android.support.v7.app.AlertDialog;
import android.support.v7.app.AppCompatActivity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import barlas.noaa.R;
import barlas.noaa.buoy.BuoyExpression;
import barlas.noaa.buoy.BuoyFunction;
import barlas.noaa.buoy.BuoyFunctionOperand;
import barlas.noaa.buoy.BuoyLiteralOperand;
import barlas.noaa.buoy.BuoyMetric;
import barlas.noaa.buoy.BuoyOperand;
import barlas.noaa.buoy.BuoyOperator;

public class ConditionActivity extends AppCompatActivity {

    private static final String AGGREGATE_HINT = "Number of values";
    private static final String EXACT_VALUE_HINT = "Exact value";

    private static final String EXTRA_EXPRESSION = "expression";

    private static final String EXTRA_METRIC = "metric";
    private static final String EXTRA_OPERATOR = "operator";
    private static final String EXTRA_FUNCTION = "function";

    String[] METRICS = {
            "Wave height",
            "Wave direction",
            "Dominant period",
            "Average period",
            "Wind speed",
            "Gust speed",
            "Wind direction",
            "Air temperature",
            "Water temperature"
    };

    String[] OPERATION = {
            "Less than",
            "Less than or equal to",
            "Greater than",
            "Greater than or equal to",
            "Equals"
    };

    String[] AGGREGATION = {
            "Minimum of previous",
            "Maximum of previous",
            "Average of previous",
    };

    String LITERAL = "Exact value";

    String[] AGGREGATION_DISPLAY = {AGGREGATION[0], AGGREGATION[1], AGGREGATION[2], LITERAL};

    private BuoyMetric metric;
    private BuoyOperator operator;
    private BuoyFunction function;

    TextView metricTextView;
    TextView operationTextView;
    TextView aggregationTextView;
    EditText literalEditText;
    TextInputLayout literalTextLayout;
    LinearLayout metricLayout;
    LinearLayout operationLayout;
    LinearLayout aggregationLayout;

    @Override
    @SuppressWarnings("unchecked")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_condition);

        metricTextView = (TextView) findViewById(R.id.txt_metric);
        operationTextView = (TextView) findViewById(R.id.txt_operation);
        aggregationTextView = (TextView) findViewById(R.id.txt_aggregation);
        literalEditText = (EditText) findViewById(R.id.edit_literal);
        literalTextLayout = (TextInputLayout) findViewById(R.id.layout_literal);
        metricLayout = (LinearLayout) findViewById(R.id.layout_metric);
        operationLayout = (LinearLayout) findViewById(R.id.layout_operation);
        aggregationLayout = (LinearLayout) findViewById(R.id.layout_aggregation);

        BuoyExpression expression = (BuoyExpression) getIntent().getSerializableExtra(EXTRA_EXPRESSION);

        if (savedInstanceState != null) {
            initFromBundle(savedInstanceState);
        } else if (expression != null) {
            initFromExpression(expression);
            syncLiteralState(expression);
        } else {
            metric = BuoyMetric.WAVE_HEIGHT;
            operator = BuoyOperator.GREATER_THAN;
            function = null;
        }

        syncMetricState();
        syncOperationState();
        syncAggregationState();

        metricLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final DialogClickListener listener = new DialogClickListener();

                new AlertDialog.Builder(ConditionActivity.this)
                        .setTitle("Select Metric")
                        .setSingleChoiceItems(METRICS, metric.ordinal(), listener)
                        .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int id) {
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        metric = BuoyMetric.values()[listener.selected];
                                        syncMetricState();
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
                final DialogClickListener listener = new DialogClickListener();

                new AlertDialog.Builder(ConditionActivity.this)
                        .setTitle("Select Comparison")
                        .setSingleChoiceItems(OPERATION, operator.ordinal(), listener)
                        .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int id) {
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        operator = BuoyOperator.values()[listener.selected];
                                        syncOperationState();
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
                final DialogClickListener listener = new DialogClickListener();

                new AlertDialog.Builder(ConditionActivity.this)
                        .setTitle("Select Comparison")
                        .setSingleChoiceItems(AGGREGATION_DISPLAY, function != null ? function.ordinal() : AGGREGATION_DISPLAY.length - 1, listener)
                        .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int id) {
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        function = listener.selected < BuoyFunction.values().length
                                                ? BuoyFunction.values()[listener.selected]
                                                : null;
                                        syncAggregationState();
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

        getSupportActionBar().setDisplayShowTitleEnabled(true);
        getSupportActionBar().setDisplayShowHomeEnabled(true);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setHomeAsUpIndicator(R.drawable.ic_clear_white_24dp);
        getSupportActionBar().setTitle("Condition Editor");
    }

    class DialogClickListener implements DialogInterface.OnClickListener {
        int selected;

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
    }

    private void flushToBundle(Bundle bundle) {
        bundle.putSerializable(EXTRA_METRIC, metric);
        bundle.putSerializable(EXTRA_OPERATOR, operator);
        bundle.putSerializable(EXTRA_FUNCTION, function);
    }

    private void initFromExpression(BuoyExpression expression) {
        metric = ((BuoyFunctionOperand) expression.getLeft()).getMetric();
        operator = expression.getOperator();
        if (expression.getRight() instanceof BuoyFunctionOperand) {
            BuoyFunctionOperand right = (BuoyFunctionOperand) expression.getRight();
            function = right.getFunction();
        } else {
            function = null;
        }
    }

    private void syncMetricState() {
        metricTextView.setText(METRICS[metric.ordinal()]);
    }

    private void syncOperationState() {
        operationTextView.setText(OPERATION[operator.ordinal()]);
    }

    private void syncAggregationState() {
        aggregationTextView.setText(function != null ? AGGREGATION[function.ordinal()] : LITERAL);
        literalTextLayout.setHint(function != null ? AGGREGATE_HINT : EXACT_VALUE_HINT);
        literalEditText.setInputType(function != null ? EditorInfo.TYPE_CLASS_NUMBER : EditorInfo.TYPE_CLASS_NUMBER | EditorInfo.TYPE_NUMBER_FLAG_DECIMAL);
    }

    private void syncLiteralState(BuoyExpression expression) {
        if (expression.getRight() instanceof BuoyFunctionOperand) {
            BuoyFunctionOperand right = (BuoyFunctionOperand) expression.getRight();
            literalEditText.setText("" + (right.getFrom() - right.getTo()));
        } else {
            BuoyLiteralOperand right = (BuoyLiteralOperand) expression.getRight();
            literalEditText.setText("" + right.getLiteral());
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
                Integer functionArgument;
                try {
                    functionArgument = Integer.parseInt(literalEditText.getText().toString());
                } catch (Exception e) {
                    functionArgument = null;
                }

                if (functionArgument == null || functionArgument < 1 || functionArgument > 20) {
                    literalTextLayout.setError("Enter number of values between 1 and 20");
                    return true;
                }

                right = new BuoyFunctionOperand(metric, function, 1 + functionArgument, 1);
            } else {
                Double literal;
                try {
                    literal = Double.parseDouble(literalEditText.getText().toString());
                } catch (Exception e) {
                    literal = null;
                }

                if (literal == null || literal < 0 || literal > 1000) {
                    literalTextLayout.setError("Enter exact value between 0 and 1000");
                    return true;
                }

                right = new BuoyLiteralOperand(literal);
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
