package barlas.noaa.android.activity;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.support.design.widget.FloatingActionButton;
import android.support.v4.app.Fragment;
import android.support.v7.app.AlertDialog;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import barlas.noaa.R;
import barlas.noaa.function.Callback;
import barlas.noaa.function.CountDownCallback;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;
import barlas.noaa.tide.db.AsyncTideDb;
import barlas.noaa.tide.db.TideDbLocator;
import barlas.noaa.tide.db.TideRule;
import barlas.noaa.tide.task.TideTask;
import barlas.noaa.tide.task.TideTaskLocator;

public class TideAlertFragment extends Fragment {

    private static final int REQUEST_ADD_ALERT = 10000;
    private static final int REQUEST_EDIT_ALERT = 10001;

    private static final String EXTRA_RULE_ID = "ruleid";

    private static final String DIALOG_TITLE_REMOVE = "Remove Alerts";
    private static final String BUTTON_OK = "OK";
    private static final String BUTTON_CANCEL = "Cancel";
    private static final String FORMAT_STATION_COUNT = "%d tide stations enabled";
    private static final String EMPTY_TEXT = "No tide alerts configured.";

    private AsyncTideDb tideDb;
    private Logger logger;
    private TideTask tideTask;

    private TextView emptyView;
    private ListView listView;
    private Activity activity;
    private RulesListAdapter listAdapter;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        super.onCreateView(inflater, container, savedInstanceState);

        activity = getActivity();

        logger = ((LoggerLocator) activity.getApplication()).logger();
        tideTask = ((TideTaskLocator) activity.getApplication()).tideTask();

        View layout = inflater.inflate(R.layout.fragment_tide_alerts, null);
        FloatingActionButton fab = (FloatingActionButton) layout.findViewById(R.id.fab);
        fab.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startAlertEditorActivity();
            }
        });

        emptyView = (TextView) layout.findViewById(R.id.txt_empty);

        listAdapter = new RulesListAdapter();
        listView = (ListView) layout.findViewById(R.id.list);
        listView.setAdapter(listAdapter);

        tideDb = ((TideDbLocator) activity.getApplication()).asyncTideDb();
        tideDb.getRules(new TideRuleCallback());

        return layout;
    }

    class TideRuleCallback implements Callback<Map<Long, TideRule>> {
        @Override
        public void onSuccess(Map<Long, TideRule> rules) {
            displayRulesInUiThread(rules);
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying tide rules", t);
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == Activity.RESULT_OK) {
            if (requestCode == REQUEST_ADD_ALERT || requestCode == REQUEST_EDIT_ALERT) {
                tideDb.getRules(new TideRuleCallback());
            }
        }
    }

    private void displayRulesInUiThread(Map<Long, TideRule> map) {
        final List<RuleTuple> tuples = getTuples(map);

        activity.runOnUiThread(new Runnable() {
            public void run() {
                emptyView.setText(tuples.isEmpty() ? EMPTY_TEXT : "");
                listAdapter.rules.clear();
                listAdapter.rules.addAll(tuples);
                listAdapter.notifyDataSetChanged();
                listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                    public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                        startAlertEditorActivity(position);
                    }
                });
            }
        });
    }

    private static List<RuleTuple> getTuples(Map<Long, TideRule> map) {
        List<RuleTuple> tuples = new ArrayList<>();
        for (Map.Entry<Long, TideRule> entry : map.entrySet()) {
            tuples.add(new RuleTuple(entry.getValue(), entry.getKey()));
        }
        Collections.sort(tuples);
        return tuples;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHasOptionsMenu(true);
    }

    @Override
    public void onPrepareOptionsMenu(Menu menu) {
        super.onPrepareOptionsMenu(menu);
        menu.findItem(R.id.sort).setVisible(false);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.remove) {
            String[] names = getRuleNames();
            if (names.length == 0) {
                Toast.makeText(activity, EMPTY_TEXT, Toast.LENGTH_SHORT).show();
                return super.onOptionsItemSelected(item);
            }

            final SimpleDialogMultiChoiceListener listener = new SimpleDialogMultiChoiceListener();

            new AlertDialog.Builder(activity)
                    .setTitle(DIALOG_TITLE_REMOVE)
                    .setMultiChoiceItems(names, null, listener)
                    .setPositiveButton(BUTTON_OK, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int id) {
                            DeleteAlertCallback callback = new DeleteAlertCallback(listener.selected().size());
                            for (int index : listener.selected()) {
                                tideDb.deleteRule(listAdapter.rules.get(index).id, callback);
                            }
                        }
                    })
                    .setNegativeButton(BUTTON_CANCEL, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int id) {
                        }
                    })
                    .create()
                    .show();

            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    class DeleteAlertCallback extends CountDownCallback<Void> {
        DeleteAlertCallback(int count) {
            super(count);
        }

        @Override
        public void onSuccess(Void v, boolean done) {
            if (done) {
                tideTask.start("TideAlertFragment");
                tideDb.getRules(new TideRuleCallback());
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred deleting alert", t);
        }
    }

    private String[] getRuleNames() {
        String[] names = new String[listAdapter.rules.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = listAdapter.rules.get(i).rule.getName();
        }
        return names;
    }

    protected void startAlertEditorActivity() {
        Intent intent = new Intent(activity, TideAlertActivity.class);
        ;
        startActivityForResult(intent, REQUEST_ADD_ALERT);
    }

    private void startAlertEditorActivity(int position) {
        RuleTuple tuple = listAdapter.rules.get(position);
        Intent intent = new Intent(activity, TideAlertActivity.class);
        intent.putExtra(EXTRA_RULE_ID, tuple.id);
        startActivityForResult(intent, REQUEST_EDIT_ALERT);
    }

    class RulesListAdapter extends BaseAdapter {
        final List<RuleTuple> rules = new ArrayList<>();

        @Override
        public int getCount() {
            return rules.size();
        }

        @Override
        public Object getItem(int position) {
            return rules.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            final RuleTuple tuple = rules.get(position);
            TideRule rule = tuple.rule;

            ViewGroup container;
            if (convertView == null) {
                container = (ViewGroup) LayoutInflater.from(getContext()).inflate(R.layout.listitem_tide_alert, null);
            } else {
                container = (ViewGroup) convertView;
            }

            final CheckBox enabledCheckbox = (CheckBox) container.findViewById(R.id.chk_enabled);
            TextView nameView = (TextView) container.findViewById(R.id.txt_alert_name);
            TextView stationsView = (TextView) container.findViewById(R.id.txt_tide_stations);

            enabledCheckbox.setChecked(rule.isEnabled());
            nameView.setText(rule.getName());
            stationsView.setText(String.format(FORMAT_STATION_COUNT, rule.getStationIds().size()));

            enabledCheckbox.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    tideDb.updateRule(tuple.id, enabledCheckbox.isChecked(), new EnabledCallback());
                }
            });

            return container;
        }
    }

    class EnabledCallback implements Callback<Void> {
        @Override
        public void onSuccess(Void v) {
            tideTask.start("TideAlertFragment");
            tideDb.getRules(new TideRuleCallback());
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred changing enabled state", t);
        }
    }

    public static class RuleTuple implements Comparable<RuleTuple> {
        final TideRule rule;
        final long id;

        RuleTuple(TideRule rule, long id) {
            this.rule = rule;
            this.id = id;
        }

        @Override
        public int compareTo(RuleTuple rt) {
            return rule.getName().compareToIgnoreCase(rt.rule.getName());
        }
    }
}
