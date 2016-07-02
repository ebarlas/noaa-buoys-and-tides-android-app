package barlas.noaa.android.activity;

import android.app.Activity;
import android.support.v4.app.Fragment;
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
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import barlas.noaa.R;
import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyObservation;
import barlas.noaa.buoy.BuoyRule;
import barlas.noaa.buoy.Buoys;
import barlas.noaa.buoy.db.AsyncBuoyDb;
import barlas.noaa.buoy.db.BuoyDbLocator;
import barlas.noaa.function.Callback;
import barlas.noaa.function.CountDownCallback;
import barlas.noaa.geolocation.AlphabeticComparator;
import barlas.noaa.geolocation.Station;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;

public class BuoyAlertFragment extends Fragment {

    private static final int REQUEST_ADD_ALERT = 10000;
    private static final int REQUEST_EDIT_ALERT = 10001;

    private static final int MAX_OBS = 20;

    private static final String EXTRA_RULE_ID = "ruleid";
    private static final String EXTRA_BUOY = "buoy";

    private static final String FORMAT_BUOY_COUNT = "%d buoys enabled";
    private static final String FORMAT_CONDITION_COUNT = "%d conditions defined";

    private static final String EMPTY_TEXT = "No buoy alerts configured.";

    private static final String TITLE_DIALOG_BUOYS = "Alerting Buoys";
    private static final String TITLE_DIALOG_REMOVE = "Remove Alerts";

    private static final String BUTTON_OK = "OK";
    private static final String BUTTON_CANCEL = "Cancel";

    private AsyncBuoyDb buoyDb;
    private Logger logger;

    private TextView emptyView;
    private ListView listView;
    private Activity activity;
    private AlertRulesListAdapter listAdapter;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        super.onCreateView(inflater, container, savedInstanceState);

        activity = getActivity();

        logger = ((LoggerLocator) activity.getApplication()).logger();

        View layout = inflater.inflate(R.layout.fragment_buoy_alerts, null);
        FloatingActionButton fab = (FloatingActionButton) layout.findViewById(R.id.fab);
        fab.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startAlertEditorActivity();
            }
        });

        emptyView = (TextView) layout.findViewById(R.id.txt_empty);

        listAdapter = new AlertRulesListAdapter();
        listView = (ListView) layout.findViewById(R.id.list);
        listView.setAdapter(listAdapter);

        buoyDb = ((BuoyDbLocator) activity.getApplication()).asyncBuoyDb();
        buoyDb.getRules(new BuoyRuleCallback());

        return layout;
    }

    private class BuoyRuleCallback implements Callback<Map<Long, BuoyRule>> {
        @Override
        public void onSuccess(Map<Long, BuoyRule> rules) {
            displayRulesInUiThread(rules);

            Set<String> ids = collectBuoyIds(rules);
            AtomicInteger countDown = new AtomicInteger(ids.size());
            for (String id : ids) {
                buoyDb.getObservations(id, MAX_OBS, new BuoyObservationCallback(countDown, id));
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying buoy rules", t);
        }
    }

    private class BuoyObservationCallback extends CountDownCallback<List<BuoyObservation>> {
        final String buoyId;

        BuoyObservationCallback(AtomicInteger countDown, String buoyId) {
            super(countDown);
            this.buoyId = buoyId;
        }

        @Override
        protected void onSuccess(final List<BuoyObservation> obs, boolean done) {
            activity.runOnUiThread(new Runnable() {
                public void run() {
                    listAdapter.observations.put(buoyId, obs);
                }
            });

            if (done) {
                activity.runOnUiThread(new Runnable() {
                    public void run() {
                        listAdapter.notifyDataSetChanged();
                    }
                });
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying observations", t);
        }
    }

    private static Set<String> collectBuoyIds(Map<Long, BuoyRule> rules) {
        Set<String> ids = new HashSet<>();
        for (BuoyRule rule : rules.values()) {
            ids.addAll(rule.getBuoyIds());
        }
        return ids;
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

    private List<RuleTuple> collect(Map<Long, BuoyRule> map) {
        List<RuleTuple> list = new ArrayList<>();
        for (Map.Entry<Long, BuoyRule> entry : map.entrySet()) {
            list.add(new RuleTuple(entry.getValue(), entry.getKey()));
        }
        Collections.sort(list);
        return list;
    }

    private void displayRulesInUiThread(Map<Long, BuoyRule> map) {
        final List<RuleTuple> tuples = collect(map);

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
            String[] names = listAdapter.getRuleNames();
            if (names.length == 0) {
                Toast.makeText(activity, EMPTY_TEXT, Toast.LENGTH_SHORT).show();
                return super.onOptionsItemSelected(item);
            }

            final SimpleDialogMultiChoiceListener listener = new SimpleDialogMultiChoiceListener();

            new AlertDialog.Builder(activity)
                    .setTitle(TITLE_DIALOG_REMOVE)
                    .setMultiChoiceItems(names, null, listener)
                    .setPositiveButton(BUTTON_OK, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int id) {
                            DeleteAlertCallback callback = new DeleteAlertCallback(listener.selected().size());
                            for (int index : listener.selected()) {
                                buoyDb.deleteRule(listAdapter.rules.get(index).id, callback);
                            }
                        }
                    })
                    .setNegativeButton(BUTTON_CANCEL, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int id) {}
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

    private void startAlertEditorActivity() {
        Intent intent = new Intent(activity, BuoyAlertActivity.class);;
        startActivityForResult(intent, REQUEST_ADD_ALERT);
    }

    private void startAlertEditorActivity(int position) {
        RuleTuple tuple = listAdapter.rules.get(position);
        Intent intent = new Intent(activity, BuoyAlertActivity.class);
        intent.putExtra(EXTRA_RULE_ID, tuple.id);
        startActivityForResult(intent, REQUEST_EDIT_ALERT);
    }

    class AlertRulesListAdapter extends BaseAdapter {
        final List<RuleTuple> rules = new ArrayList<>();
        final Map<String, List<BuoyObservation>> observations = new HashMap<>();

        private String[] getRuleNames() {
            String[] names = new String[rules.size()];
            for (int i=0; i<names.length; i++) {
                names[i] = rules.get(i).rule.getName();
            }
            return names;
        }

        private Set<String> getAlerting(BuoyRule rule) {
            Set<String> ids = new HashSet<>();

            for (String buoyId : rule.getBuoyIds()) {
                List<BuoyObservation> obs = observations.get(buoyId);
                if (obs != null && !obs.isEmpty() && rule.evaluate(obs)) {
                    ids.add(buoyId);
                }
            }

            return ids;
        }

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
            BuoyRule rule = tuple.rule;
            final Set<String> alerting = getAlerting(rule);

            ViewGroup container;
            if (convertView == null) {
                container = (ViewGroup) LayoutInflater.from(getContext()).inflate(R.layout.listitem_buoy_alert, null);
            } else {
                container = (ViewGroup) convertView;
            }

            final CheckBox enabledCheckbox = (CheckBox) container.findViewById(R.id.chk_enabled);
            TextView nameView = (TextView) container.findViewById(R.id.txt_alert_name);
            TextView buoysView = (TextView) container.findViewById(R.id.txt_buoys);
            TextView conditionsView = (TextView) container.findViewById(R.id.txt_conditions);
            ImageView imageView = (ImageView) container.findViewById(R.id.img_alert);

            enabledCheckbox.setChecked(rule.isEnabled());
            nameView.setText(rule.getName());
            buoysView.setText(String.format(FORMAT_BUOY_COUNT, rule.getBuoyIds().size()));
            conditionsView.setText(String.format(FORMAT_CONDITION_COUNT, rule.getExpressions().size()));
            imageView.setImageResource(!alerting.isEmpty() ? R.drawable.ic_star_pink_24dp : 0);

            if (!alerting.isEmpty()) {
                imageView.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        showAlertingBuoysDialog(alerting);
                    }
                });
            }

            enabledCheckbox.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    buoyDb.updateRule(tuple.id, enabledCheckbox.isChecked(), new EnabledCallback());
                }
            });

            return container;
        }

    }

    private List<Buoy> toBuoys(Set<String> ids) {
        List<Buoy> list = new ArrayList<>();
        for (String id : ids) {
            list.add(Buoys.getBuoy(id));
        }
        Collections.sort(list, new AlphabeticComparator<Buoy>());
        return list;
    }

    private void showAlertingBuoysDialog(Set<String> ids) {
        final List<Buoy> list = toBuoys(ids);
        String[] names = Station.getStationNames(list);

        new AlertDialog.Builder(activity)
                .setTitle(TITLE_DIALOG_BUOYS)
                .setItems(names, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int which) {
                        startBuoyObservationActivity(list.get(which));
                    }
                })
                .create()
                .show();
    }

    private void startBuoyObservationActivity(Buoy buoy) {
        Intent intent = new Intent(activity, BuoyActivity.class);
        intent.putExtra(EXTRA_BUOY, buoy);
        startActivity(intent);
    }

    private class EnabledCallback implements Callback<Void> {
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
