package barlas.noaa.android.activity;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.support.design.widget.TextInputLayout;
import android.support.v7.app.AlertDialog;
import android.support.v7.app.AppCompatActivity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import barlas.noaa.R;
import barlas.noaa.function.Callback;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;
import barlas.noaa.sound.SoundRepository;
import barlas.noaa.tide.TideStation;
import barlas.noaa.tide.TideStations;
import barlas.noaa.tide.db.AsyncTideDb;
import barlas.noaa.tide.db.DuplicateRuleNameException;
import barlas.noaa.tide.db.TideConfiguration;
import barlas.noaa.tide.db.TideDbLocator;
import barlas.noaa.tide.db.TideRule;
import barlas.noaa.tide.task.TideTask;
import barlas.noaa.tide.task.TideTaskLocator;

public class TideAlertActivity extends AppCompatActivity {

    private static final Pattern PATTERN_NAME = Pattern.compile("[a-zA-Z0-9 ]+");

    private static final String EXTRA_STATION_IDS = "stationids";
    private static final String EXTRA_STATION_OPTIONS = "stationopts";
    private static final String EXTRA_SOUND = "sound";

    private static final String EXTRA_RULE_ID = "ruleid";

    private Long ruleId;

    private List<TideStation> tideStationOptions;
    private Set<String> tideStationIds;
    private String sound;

    private EditText nameEditText;
    private CheckBox enabledCheckBox;
    private CheckBox highTideCheckBox;
    private CheckBox lowTideCheckBox;
    private LinearLayout tideStationLayout;
    private TextView tideStationTextView;
    private TextInputLayout nameLayout;
    private LinearLayout soundLayout;
    private TextView soundTextView;

    private AsyncTideDb tideDb;
    private TideTask tideTask;
    private Logger logger;

    @Override
    @SuppressWarnings("unchecked")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        tideDb = ((TideDbLocator) getApplication()).asyncTideDb();
        tideTask = ((TideTaskLocator) getApplication()).tideTask();
        logger = ((LoggerLocator) getApplication()).logger();

        Intent intent = getIntent();
        if (intent.hasExtra(EXTRA_RULE_ID)) {
            ruleId = getIntent().getLongExtra(EXTRA_RULE_ID, 0);
        }

        setContentView(R.layout.activity_tide_alert);

        nameEditText = (EditText) findViewById(R.id.txt_name);
        nameLayout = (TextInputLayout) findViewById(R.id.layout_name);
        enabledCheckBox = (CheckBox) findViewById(R.id.chk_enabled);
        highTideCheckBox = (CheckBox) findViewById(R.id.chk_hightide);
        lowTideCheckBox = (CheckBox) findViewById(R.id.chk_lowtide);
        tideStationLayout = (LinearLayout) findViewById(R.id.layout_tide_stations);
        tideStationTextView = (TextView) findViewById(R.id.txt_tide_stations);
        soundLayout = (LinearLayout) findViewById(R.id.layout_sound);
        soundTextView = (TextView) findViewById(R.id.txt_sound);

        getSupportActionBar().setDisplayShowTitleEnabled(true);
        getSupportActionBar().setDisplayShowHomeEnabled(true);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setHomeAsUpIndicator(R.drawable.ic_clear_white_24dp);
        getSupportActionBar().setTitle("Alert Editor");

        if (savedInstanceState != null) {
            tideStationIds = (Set) savedInstanceState.getSerializable(EXTRA_STATION_IDS);
            tideStationOptions = (List) savedInstanceState.getSerializable(EXTRA_STATION_OPTIONS);
            sound = savedInstanceState.getString(EXTRA_SOUND);
            setTideStationLayoutListener();
            setSoundLayoutListener();
            syncCustomFromState();
        } else {
            tideDb.getConfigurations(true, new TideConfigCallback());
        }
    }

    class TideConfigCallback implements Callback<List<TideConfiguration>> {
        @Override
        public void onSuccess(List<TideConfiguration> configurations) {
            tideStationOptions = toTideStations(configurations);

            if (ruleId != null) {
                tideDb.getRule(ruleId, new RuleCallback());
            } else {
                renderEmpty();
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying tide configurations", t );
        }
    }

    void renderEmpty() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                tideStationIds = new HashSet<>();
                setSoundLayoutListener();
                setTideStationLayoutListener();
                syncCustomFromState();
            }
        });
    }

    class RuleCallback implements Callback<TideRule> {
        @Override
        public void onSuccess(final TideRule rule) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    nameEditText.setText(rule.getName());
                    enabledCheckBox.setChecked(rule.isEnabled());
                    highTideCheckBox.setChecked(rule.isHighTide());
                    lowTideCheckBox.setChecked(rule.isLowTide());
                    tideStationIds = rule.getStationIds();
                    sound = rule.getSound();
                    setTideStationLayoutListener();
                    setSoundLayoutListener();
                    syncCustomFromState();
                }
            });
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying tide rule", t);
        }
    }

    private void setSoundLayoutListener() {
        soundLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Integer selected = SoundRepository.findIndex(sound);

                final AudioOptionClickListener listener = new AudioOptionClickListener();

                new AlertDialog.Builder(TideAlertActivity.this)
                        .setTitle("Select Sound")
                        .setSingleChoiceItems(SoundRepository.options(), selected + 1, listener)
                        .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int id) {
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        sound = listener.selected == 0 ? null : SoundRepository.getName(listener.selected - 1);
                                        syncCustomFromState();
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
    }

    class AudioOptionClickListener implements DialogInterface.OnClickListener {
        int selected;

        @Override
        public void onClick(DialogInterface dialog, int which) {
            selected = which;

            if (which > 0) {
                Uri uri = Uri.parse("android.resource://" + TideAlertActivity.this.getPackageName() + "/" + SoundRepository.getResource(which-1));
                MediaPlayer mp = MediaPlayer.create(TideAlertActivity.this, uri);
                mp.start();
            }
        }
    }

    private void setTideStationLayoutListener() {
        tideStationLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String[] names = toTideStationNames();
                boolean[] checked = toTideStationSelections();
                final DialogCheckboxListener listener = new DialogCheckboxListener();

                new AlertDialog.Builder(TideAlertActivity.this)
                        .setTitle("Select Tide Stations")
                        .setMultiChoiceItems(names, checked, listener)
                        .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int id) {
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        tideStationIds = listener.selected;
                                        syncCustomFromState();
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
    }

    private static List<TideStation> toTideStations(List<TideConfiguration> configurations) {
        List<TideStation> tideStations = new ArrayList<>();
        for (TideStation tideStation : TideStations.getTideStations()) {
            for (TideConfiguration configuration : configurations) {
                if (tideStation.getId().equals(configuration.getId())) {
                    tideStations.add(tideStation);
                    break;
                }
            }
        }
        return tideStations;
    }

    private String[] toTideStationNames() {
        String[] names = new String[tideStationOptions.size()];
        for (int i=0; i<names.length; i++) {
            names[i] = tideStationOptions.get(i).getName();
        }
        return names;
    }

    private boolean[] toTideStationSelections() {
        boolean[] selected = new boolean[tideStationOptions.size()];
        for (int i=0; i<selected.length; i++) {
            TideStation tideStation = tideStationOptions.get(i);
            selected[i] = tideStationIds.contains(tideStation.getId());
        }
        return selected;
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putSerializable(EXTRA_STATION_IDS, (Serializable) tideStationIds);
        outState.putSerializable(EXTRA_STATION_OPTIONS, (Serializable) tideStationOptions);
        outState.putString(EXTRA_SOUND, sound);
    }

    private void syncCustomFromState() {
        tideStationTextView.setText(tideStationIds.size() + " tide stations selected");
        soundTextView.setText(sound == null ? "None" : sound);
    }

    class DialogCheckboxListener implements DialogInterface.OnMultiChoiceClickListener {
        final Set<String> selected;

        public DialogCheckboxListener() {
            Set<String> filtered = new HashSet<>();
            for (TideStation tideStation : tideStationOptions) {
                if (tideStationIds.contains(tideStation.getId())) {
                    filtered.add(tideStation.getId());
                }
            }

            // detach!
            this.selected = new HashSet<>(filtered);
        }

        @Override
        public void onClick(DialogInterface dialog, int which, boolean isChecked) {
            String id = tideStationOptions.get(which).getId();
            if (isChecked) {
                selected.add(id);
            } else if (selected.contains(id)) {
                selected.remove(id);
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
            String text = nameEditText.getText().toString();
            if (!PATTERN_NAME.matcher(text).matches()) {
                nameLayout.setError("Alphanumeric name is required");
                return true;
            }

            TideRule rule = new TideRule(text, sound, tideStationIds, enabledCheckBox.isChecked(), highTideCheckBox.isChecked(), lowTideCheckBox.isChecked());
            if (ruleId == null) {
                tideDb.createRule(rule, new CreateRuleCallback());
            } else {
                tideDb.updateRule(ruleId, rule, new UpdateRuleCallback());
            }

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

    class CreateRuleCallback implements Callback<Long> {
        @Override
        public void onSuccess(Long ruleId) {
            tideTask.start("TideAlertActivity");

            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Intent returnIntent = new Intent();
                    setResult(Activity.RESULT_OK, returnIntent);
                    finish();
                }
            });
        }

        @Override
        public void onError(Throwable t) {
            if (t instanceof DuplicateRuleNameException) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        nameLayout.setError("Name is already in use");
                    }
                });
            } else {
                logger.error("error occurred creating rule", t);
            }
        }
    }

    class UpdateRuleCallback implements Callback<Void> {
        @Override
        public void onSuccess(Void v) {
            tideTask.start("TideAlertActivity");

            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Intent returnIntent = new Intent();
                    setResult(Activity.RESULT_OK, returnIntent);
                    finish();
                }
            });
        }

        @Override
        public void onError(Throwable t) {
            if (t instanceof DuplicateRuleNameException) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        nameLayout.setError("Name is already in use");
                    }
                });
            } else {
                logger.error("error occurred updating rule", t);
            }
        }
    }

}
