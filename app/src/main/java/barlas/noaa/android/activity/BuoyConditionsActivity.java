package barlas.noaa.android.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.support.design.widget.FloatingActionButton;
import android.support.v7.app.AppCompatActivity;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import java.io.Serializable;
import java.util.List;

import barlas.noaa.R;
import barlas.noaa.buoy.BuoyExpression;
import barlas.noaa.buoy.BuoyFunctionOperand;
import barlas.noaa.buoy.BuoyLiteralOperand;

public class BuoyConditionsActivity extends AppCompatActivity {

    private static final String[] OPERATION = {
            "is less than",
            "is less than or equal to",
            "is greater than",
            "is greater than or equal to",
            "equals"
    };

    private static final String[] AGGREGATION = {
            "the minimum of previous",
            "the maximum of previous",
            "the average of previous",
    };

    private static final String EMPTY_TEXT = "No conditions configured.";

    private static final String TITLE = "Conditions Editor";

    private static final int REQUEST_ADD_CONDITION = 10000;

    private static final String EXTRA_EXPRESSIONS = "expressions";
    private static final String EXTRA_EXPRESSION = "expression";

    private List<BuoyExpression> expressions;

    private TextView emptyView;
    private ConditionsListAdapter listAdapter;

    @Override
    @SuppressWarnings("unchecked")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_buoy_conditions);

        ListView listView = (ListView) findViewById(R.id.list_conditions);
        FloatingActionButton fab = (FloatingActionButton) findViewById(R.id.fab);

        initFromIntent(getIntent());
        if (savedInstanceState != null) {
            initFromBundle(savedInstanceState);
        }

        listAdapter = new ConditionsListAdapter();
        listView.setAdapter(listAdapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                startConditionEditorActivity(position);
            }
        });

        fab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startConditionEditorActivity();
            }
        });

        emptyView = (TextView) findViewById(R.id.txt_empty);
        showOrHideEmptyText();

        getSupportActionBar().setDisplayShowTitleEnabled(true);
        getSupportActionBar().setDisplayShowHomeEnabled(true);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setHomeAsUpIndicator(R.drawable.ic_clear_white_24dp);
        getSupportActionBar().setTitle(TITLE);
    }

    private void showOrHideEmptyText() {
        emptyView.setText(expressions.isEmpty() ? EMPTY_TEXT : "");
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        flushToBundle(outState);
    }

    @SuppressWarnings("unchecked")
    private void initFromIntent(Intent intent) {
        expressions = (List) intent.getSerializableExtra(EXTRA_EXPRESSIONS);
    }

    @SuppressWarnings("unchecked")
    private void initFromBundle(Bundle bundle) {
        expressions = (List) bundle.getSerializable(EXTRA_EXPRESSIONS);
    }

    private void flushToBundle(Bundle bundle) {
        bundle.putSerializable(EXTRA_EXPRESSIONS, (Serializable) expressions);
    }

    private void startConditionEditorActivity() {
        Intent intent = new Intent(this, BuoyConditionActivity.class);
        startActivityForResult(intent, REQUEST_ADD_CONDITION);
    }

    private void startConditionEditorActivity(int index) {
        Intent intent = new Intent(this, BuoyConditionActivity.class);
        intent.putExtra(EXTRA_EXPRESSION, expressions.get(index));
        startActivityForResult(intent, index);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == Activity.RESULT_OK) {
            if (requestCode == REQUEST_ADD_CONDITION) {
                BuoyExpression expression = (BuoyExpression) data.getSerializableExtra(EXTRA_EXPRESSION);
                expressions.add(expression);
                listAdapter.notifyDataSetChanged();
                showOrHideEmptyText();
            } else {
                BuoyExpression expression = (BuoyExpression) data.getSerializableExtra(EXTRA_EXPRESSION);
                expressions.set(requestCode, expression);
                listAdapter.notifyDataSetChanged();
                showOrHideEmptyText();
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_dialog, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if(item.getItemId() == R.id.save) {
            Intent returnIntent = new Intent();
            returnIntent.putExtra(EXTRA_EXPRESSIONS, (Serializable) expressions);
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

    class ConditionsListAdapter extends ArrayAdapter<BuoyExpression> {
        private ConditionsListAdapter() {
            super(BuoyConditionsActivity.this, R.layout.listitem_buoy_condition, expressions);
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            final BuoyExpression expression = expressions.get(position);

            ViewGroup container;
            if (convertView == null) {
                container = (ViewGroup) LayoutInflater.from(getContext()).inflate(R.layout.listitem_buoy_condition, null);
            } else {
                container = (ViewGroup) convertView;
            }

            String text = "";

            BuoyFunctionOperand left = (BuoyFunctionOperand) expression.getLeft();
            text += left.getMetric().label() + " ";
            text += OPERATION[expression.getOperator().ordinal()] + " ";
            if (expression.getRight() instanceof BuoyFunctionOperand) {
                BuoyFunctionOperand right = (BuoyFunctionOperand) expression.getRight();
                text += AGGREGATION[right.getFunction().ordinal()] + " ";
                text += "" + (right.getFrom() - right.getTo()) + " ";
                text += "observations";
            } else {
                BuoyLiteralOperand right = (BuoyLiteralOperand) expression.getRight();
                text += (int)right.getLiteral() + " ";
                text += left.getMetric().unit();
            }

            TextView descriptionTextView = (TextView) container.findViewById(R.id.txt_description);
            descriptionTextView.setText(text);

            TextView deleteTextView = (TextView) container.findViewById(R.id.txt_delete);
            deleteTextView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    expressions.remove(expression);
                    listAdapter.notifyDataSetChanged();
                    showOrHideEmptyText();
                }
            });

            return container;
        }

    }

}
