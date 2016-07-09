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
import android.widget.Toast;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import barlas.noaa.R;
import barlas.noaa.sound.SoundRepository;
import barlas.noaa.buoy.Buoy;
import barlas.noaa.buoy.BuoyConfiguration;
import barlas.noaa.buoy.BuoyExpression;
import barlas.noaa.buoy.BuoyRule;
import barlas.noaa.buoy.Buoys;
import barlas.noaa.buoy.db.AsyncBuoyDb;
import barlas.noaa.buoy.db.BuoyDbLocator;
import barlas.noaa.buoy.db.DuplicateRuleNameException;
import barlas.noaa.function.Callback;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;

public class BuoyAlertActivity extends AppCompatActivity {

    private static final Pattern PATTERN_NAME = Pattern.compile("[a-zA-Z0-9\\-\\+\\. ]+");

    private static final String TITLE = "Alert Editor";

    private static final String MSG_NAME_INVALID = "Alphanumeric name is required";
    private static final String MSG_NAME_DUP = "Name is already in use";

    private static final String MSG_BUOYS_DISABLED = "All buoys are disabled.";
    private static final String TITLE_DIALOG_BUOYS = "Select Buoys";
    private static final String TITLE_DIALOG_SOUND = "Select Sound";
    private static final String BUTTON_OK = "OK";
    private static final String BUTTON_CANCEL = "Cancel";

    private static final String FORMAT_BUOYS = "%d buoys selected";
    private static final String FORMAT_CONDITIONS = "%d conditions";
    private static final String SOUND_NONE = "None";

    private static final int REQUEST_EDIT_CONDITIONS = 42;

    private static final String EXTRA_EXPRESSIONS = "expressions";
    private static final String EXTRA_BUOY_IDS = "buoyids";
    private static final String EXTRA_BUOY_OPTIONS = "buoyopts";
    private static final String EXTRA_SOUND = "sound";

    private static final String EXTRA_RULE_ID = "ruleid";

    private Long ruleId;

    private List<Buoy> buoyOptions;
    private Set<String> buoyIds;
    private List<BuoyExpression> expressions;
    private String sound;

    private EditText nameEditText;
    private CheckBox enabledCheckBox;
    private LinearLayout buoyLayout;
    private TextView buoyTextView;
    private LinearLayout conditionsLayout;
    private TextView conditionsTextView;
    private TextInputLayout nameLayout;
    private LinearLayout soundLayout;
    private TextView soundTextView;

    private AsyncBuoyDb buoyDb;
    private Logger logger;

    @Override
    @SuppressWarnings("unchecked")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        buoyDb = ((BuoyDbLocator) getApplication()).asyncBuoyDb();
        logger = ((LoggerLocator) getApplication()).logger();

        // save rule id for pre-existing buoy alerts
        Intent intent = getIntent();
        if (intent.hasExtra(EXTRA_RULE_ID)) {
            ruleId = getIntent().getLongExtra(EXTRA_RULE_ID, 0);
        }

        setContentView(R.layout.activity_buoy_alert);

        nameEditText = (EditText) findViewById(R.id.txt_name);
        nameLayout = (TextInputLayout) findViewById(R.id.layout_name);
        enabledCheckBox = (CheckBox) findViewById(R.id.chk_enabled);
        buoyLayout = (LinearLayout) findViewById(R.id.layout_buoys);
        buoyTextView = (TextView) findViewById(R.id.txt_buoys);
        conditionsLayout = (LinearLayout) findViewById(R.id.layout_conditions);
        conditionsTextView = (TextView) findViewById(R.id.txt_conditions);
        soundLayout = (LinearLayout) findViewById(R.id.layout_sound);
        soundTextView = (TextView) findViewById(R.id.txt_sound);

        getSupportActionBar().setDisplayShowTitleEnabled(true);
        getSupportActionBar().setDisplayShowHomeEnabled(true);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setHomeAsUpIndicator(R.drawable.ic_clear_white_24dp);
        getSupportActionBar().setTitle(TITLE);

        // restore previous state, if it exists
        if (savedInstanceState != null) {
            expressions = (List) savedInstanceState.getSerializable(EXTRA_EXPRESSIONS);
            buoyIds = (Set) savedInstanceState.getSerializable(EXTRA_BUOY_IDS);
            buoyOptions = (List) savedInstanceState.getSerializable(EXTRA_BUOY_OPTIONS);
            sound = savedInstanceState.getString(EXTRA_SOUND);
            setBuoyLayoutListener();
            setConditionsLayoutListener();
            setSoundLayoutListener();
            syncCustomFromState();
        } else {
            buoyDb.getConfigurations(true, new BuoyConfigCallback());
        }
    }

    class BuoyConfigCallback implements Callback<List<BuoyConfiguration>> {
        @Override
        public void onSuccess(List<BuoyConfiguration> configurations) {
            buoyOptions = toBuoys(configurations);

            if (ruleId != null) {
                buoyDb.getRule(ruleId, new RuleCallback());
            } else {
                renderEmpty();
            }
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying buoy configurations", t );
        }
    }

    void renderEmpty() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                expressions = new ArrayList<>();
                buoyIds = new HashSet<>();
                setSoundLayoutListener();
                setBuoyLayoutListener();
                setConditionsLayoutListener();
                syncCustomFromState();
            }
        });
    }

    class RuleCallback implements Callback<BuoyRule> {
        @Override
        public void onSuccess(final BuoyRule rule) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    nameEditText.setText(rule.getName());
                    enabledCheckBox.setChecked(rule.isEnabled());
                    expressions = rule.getExpressions();
                    buoyIds = rule.getBuoyIds();
                    sound = rule.getSound();
                    setBuoyLayoutListener();
                    setConditionsLayoutListener();
                    setSoundLayoutListener();
                    syncCustomFromState();
                }
            });
        }

        @Override
        public void onError(Throwable t) {
            logger.error("error occurred querying buoy rule", t);
        }
    }

    private void setSoundLayoutListener() {
        soundLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Integer selected = SoundRepository.findIndex(sound);

                final AudioOptionClickListener listener = new AudioOptionClickListener();

                new AlertDialog.Builder(BuoyAlertActivity.this)
                        .setTitle(TITLE_DIALOG_SOUND)
                        .setSingleChoiceItems(SoundRepository.options(), selected + 1, listener)
                        .setPositiveButton(BUTTON_OK, new DialogInterface.OnClickListener() {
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
                        .setNegativeButton(BUTTON_CANCEL, new DialogInterface.OnClickListener() {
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
                Uri uri = Uri.parse("android.resource://" + BuoyAlertActivity.this.getPackageName() + "/" + SoundRepository.getResource(which-1));
                MediaPlayer mp = MediaPlayer.create(BuoyAlertActivity.this, uri);
                mp.start();
            }
        }
    }

    private void setBuoyLayoutListener() {
        buoyLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String[] names = toBuoyNames();
                if (names.length == 0) {
                    Toast.makeText(BuoyAlertActivity.this, MSG_BUOYS_DISABLED, Toast.LENGTH_SHORT).show();
                    return;
                }

                boolean[] checked = toBuoySelections();
                final DialogCheckboxListener listener = new DialogCheckboxListener();

                new AlertDialog.Builder(BuoyAlertActivity.this)
                        .setTitle(TITLE_DIALOG_BUOYS)
                        .setMultiChoiceItems(names, checked, listener)
                        .setPositiveButton(BUTTON_OK, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int id) {
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        buoyIds = listener.selected;
                                        syncCustomFromState();
                                    }
                                });
                            }
                        })
                        .setNegativeButton(BUTTON_CANCEL, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int id) {
                            }
                        })
                        .create()
                        .show();
            }
        });
    }

    private void setConditionsLayoutListener() {
        conditionsLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startConditionsEditorActivity();
            }
        });
    }

    private static List<Buoy> toBuoys(List<BuoyConfiguration> configurations) {
        List<Buoy> buoys = new ArrayList<>();
        for (Buoy buoy : Buoys.getBuoys()) {
            for (BuoyConfiguration configuration : configurations) {
                if (buoy.getId().equals(configuration.getId())) {
                    buoys.add(buoy);
                    break;
                }
            }
        }
        return buoys;
    }

    private String[] toBuoyNames() {
        String[] names = new String[buoyOptions.size()];
        for (int i=0; i<names.length; i++) {
            names[i] = buoyOptions.get(i).getName();
        }
        return names;
    }

    private boolean[] toBuoySelections() {
        boolean[] selected = new boolean[buoyOptions.size()];
        for (int i=0; i<selected.length; i++) {
            Buoy buoy = buoyOptions.get(i);
            selected[i] = buoyIds.contains(buoy.getId());
        }
        return selected;
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putSerializable(EXTRA_EXPRESSIONS, (Serializable) expressions);
        outState.putSerializable(EXTRA_BUOY_IDS, (Serializable) buoyIds);
        outState.putSerializable(EXTRA_BUOY_OPTIONS, (Serializable) buoyOptions);
        outState.putString(EXTRA_SOUND, sound);
    }

    private void syncCustomFromState() {
        buoyTextView.setText(String.format(FORMAT_BUOYS, buoyIds.size()));
        conditionsTextView.setText(String.format(FORMAT_CONDITIONS, expressions.size()));
        soundTextView.setText(sound == null ? SOUND_NONE : sound);
    }

    class DialogCheckboxListener implements DialogInterface.OnMultiChoiceClickListener {
        final Set<String> selected;

        public DialogCheckboxListener() {
            Set<String> filtered = new HashSet<>();
            for (Buoy buoy : buoyOptions) {
                if (buoyIds.contains(buoy.getId())) {
                    filtered.add(buoy.getId());
                }
            }

            // detach!
            this.selected = new HashSet<>(filtered);
        }

        @Override
        public void onClick(DialogInterface dialog, int which, boolean isChecked) {
            String id = buoyOptions.get(which).getId();
            if (isChecked) {
                selected.add(id);
            } else if (selected.contains(id)) {
                selected.remove(id);
            }
        }
    }

    protected void startConditionsEditorActivity() {
        Intent intent = new Intent(this, BuoyConditionsActivity.class);
        intent.putExtra(EXTRA_EXPRESSIONS, (Serializable) expressions);
        startActivityForResult(intent, REQUEST_EDIT_CONDITIONS);
    }

    @Override
    @SuppressWarnings("unchecked")
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == Activity.RESULT_OK) {
            if (requestCode == REQUEST_EDIT_CONDITIONS) {
                expressions = (List) data.getSerializableExtra(EXTRA_EXPRESSIONS);
                syncCustomFromState();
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
                nameLayout.setError(MSG_NAME_INVALID);
                return true;
            }

            BuoyRule rule = new BuoyRule(text, expressions, buoyIds, enabledCheckBox.isChecked(), sound);
            if (ruleId == null) {
                buoyDb.createRule(rule, new CreateRuleCallback());
            } else {
                buoyDb.updateRule(ruleId, rule, new UpdateRuleCallback());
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
                        nameLayout.setError(MSG_NAME_DUP);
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
                        nameLayout.setError(MSG_NAME_DUP);
                    }
                });
            } else {
                logger.error("error occurred updating rule", t);
            }
        }
    }

}
