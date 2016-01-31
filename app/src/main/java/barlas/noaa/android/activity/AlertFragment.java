package barlas.noaa.android.activity;

import android.app.Activity;
import android.app.Fragment;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.support.design.widget.FloatingActionButton;
import android.support.v7.app.AlertDialog;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import barlas.noaa.R;
import barlas.noaa.buoy.BuoyRule;
import barlas.noaa.buoy.db.AsyncBuoyDb;
import barlas.noaa.buoy.db.BuoyDbLocator;
import barlas.noaa.function.Callback;
import barlas.noaa.function.CountDownCallback;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;

public class AlertFragment extends Fragment {

    static final int REQUEST_ADD_ALERT = 10000;
    static final int REQUEST_EDIT_ALERT = 10001;

    private static final String EXTRA_RULE_ID = "ruleid";

    private final List<RuleTuple> rules = new ArrayList<>();

    AsyncBuoyDb buoyDb;
    Logger logger;

    FloatingActionButton fab;
    ListView listView;

    Activity activity;
    AlertRulesListAdapter listAdapter;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        super.onCreateView(inflater, container, savedInstanceState);

        activity = getActivity();

        logger = ((LoggerLocator) activity.getApplication()).logger();

        View layout = inflater.inflate(R.layout.fragment_alerts, null);
        fab = (FloatingActionButton) layout.findViewById(R.id.fab);
        fab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startAlertEditorActivity();
            }
        });

        listAdapter = new AlertRulesListAdapter();
        listView = (ListView) layout.findViewById(R.id.list);
        listView.setAdapter(listAdapter);

        buoyDb = ((BuoyDbLocator) activity.getApplication()).asyncBuoyDb();
        buoyDb.getRules(new BuoyRuleCallback());

        return layout;
    }

    class BuoyRuleCallback implements Callback<Map<Long, BuoyRule>> {
        @Override
        public void onSuccess(Map<Long, BuoyRule> rules) {
            displayRulesInUiThread(rules);
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying buoy rules", t);
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == Activity.RESULT_OK) {
            if (requestCode == REQUEST_ADD_ALERT || requestCode == REQUEST_EDIT_ALERT) {
                buoyDb.getRules(new BuoyRuleCallback());
            }
        }
    }

    private void displayRulesInUiThread(final Map<Long, BuoyRule> map) {
        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                rules.clear();
                for (Map.Entry<Long, BuoyRule> entry : map.entrySet()) {
                    rules.add(new RuleTuple(entry.getValue(), entry.getKey()));
                }

                Collections.sort(rules);

                listAdapter.notifyDataSetChanged();

                listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                    @Override
                    public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                        startAlertEditorActivity(position);
                    }
                });
            }
        });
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
            final DialogCheckboxListener listener = new DialogCheckboxListener();
            String[] names = getRuleNames();

            new AlertDialog.Builder(activity)
                    .setTitle("Select Alerts")
                    .setMultiChoiceItems(names, null, listener)
                    .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int id) {
                            DeleteAlertCallback callback = new DeleteAlertCallback(listener.selected.size());
                            for (int index : listener.selected) {
                                buoyDb.deleteRule(rules.get(index).id, callback);
                            }
                        }
                    })
                    .setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                        @Override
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
                buoyDb.getRules(new BuoyRuleCallback());
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred deleting alert", t);
        }
    }

    String[] getRuleNames() {
        String[] names = new String[rules.size()];
        for (int i=0; i<names.length; i++) {
            names[i] = rules.get(i).rule.getName();
        }
        return names;
    }

    class DialogCheckboxListener implements DialogInterface.OnMultiChoiceClickListener {
        final Set<Integer> selected = new HashSet<>();

        @Override
        public void onClick(DialogInterface dialog, int which, boolean isChecked) {
            if (isChecked) {
                selected.add(which);
            } else {
                selected.remove(which);
            }
        }
    }

    protected void startAlertEditorActivity() {
        Intent intent = new Intent(activity, AlertActivity.class);;
        startActivityForResult(intent, REQUEST_ADD_ALERT);
    }

    protected void startAlertEditorActivity(int position) {
        RuleTuple tuple = rules.get(position);
        Intent intent = new Intent(activity, AlertActivity.class);
        intent.putExtra(EXTRA_RULE_ID, tuple.id);
        startActivityForResult(intent, REQUEST_EDIT_ALERT);
    }

    class AlertRulesListAdapter extends ArrayAdapter<RuleTuple> {
        private AlertRulesListAdapter() {
            super(activity, R.layout.listitem_alert, rules);
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            final RuleTuple tuple = rules.get(position);
            BuoyRule rule = tuple.rule;

            ViewGroup container;
            if (convertView == null) {
                container = (ViewGroup) LayoutInflater.from(getContext()).inflate(R.layout.listitem_alert, null);
            } else {
                container = (ViewGroup) convertView;
            }

            final CheckBox enabledCheckbox = (CheckBox) container.findViewById(R.id.chk_enabled);
            TextView nameView = (TextView) container.findViewById(R.id.txt_alert_name);
            TextView buoysView = (TextView) container.findViewById(R.id.txt_buoys);
            TextView conditionsView = (TextView) container.findViewById(R.id.txt_conditions);

            enabledCheckbox.setChecked(rule.isEnabled());
            nameView.setText(rule.getName());
            buoysView.setText(rule.getBuoyIds().size() + " buoys enabled");
            conditionsView.setText(rule.getExpressions().size() + " conditions defined");

            enabledCheckbox.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    buoyDb.updateRule(tuple.id, enabledCheckbox.isChecked(), new EnabledCallback());
                }
            });

            return container;
        }

    }

    class EnabledCallback implements Callback<Void> {
        @Override
        public void onSuccess(Void v) {
            buoyDb.getRules(new BuoyRuleCallback());
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred changing enabled state", t);
        }
    }

    public static class RuleTuple implements Comparable<RuleTuple> {
        final BuoyRule rule;
        final long id;

        RuleTuple(BuoyRule rule, long id) {
            this.rule = rule;
            this.id = id;
        }

        @Override
        public int compareTo(RuleTuple rt) {
            return rule.getName().compareToIgnoreCase(rt.rule.getName());
        }
    }
}
