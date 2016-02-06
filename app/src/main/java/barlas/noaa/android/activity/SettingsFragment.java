package barlas.noaa.android.activity;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.support.v4.app.Fragment;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.TimePicker;

import barlas.noaa.R;
import barlas.noaa.settings.SettingsManager;
import barlas.noaa.settings.SettingsManagerLocator;

public class SettingsFragment extends Fragment {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        View view = inflater.inflate(R.layout.fragment_settings, null);

        final SettingsManager settingsManager = ((SettingsManagerLocator) getActivity().getApplication()).settingsManager();

        CheckBox silentCheckbox = (CheckBox) view.findViewById(R.id.chk_silent);
        final TextView silentBeforeTextView = (TextView) view.findViewById(R.id.txt_silent_before);
        final TextView silentAfterTextView = (TextView) view.findViewById(R.id.txt_silent_after);
        LinearLayout silentBeforeLayout = (LinearLayout) view.findViewById(R.id.layout_silent_before);
        LinearLayout silentAfterLayout = (LinearLayout) view.findViewById(R.id.layout_silent_after);

        silentCheckbox.setChecked(settingsManager.isSilentAfterHours());
        silentAfterTextView.setText(format(settingsManager.getSilentAfterHour(), settingsManager.getSilentAfterMinute()));
        silentBeforeTextView.setText(format(settingsManager.getSilentBeforeHour(), settingsManager.getSilentBeforeMinute()));

        silentBeforeLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                TimePickerDialog.OnTimeSetListener listener = new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker view, int hourOfDay, int minute) {
                        settingsManager.setSilentBefore(hourOfDay, minute);
                        silentBeforeTextView.setText(format(hourOfDay, minute));
                    }
                };

                new TimePickerDialog(
                        getActivity(),
                        listener,
                        settingsManager.getSilentBeforeHour(),
                        settingsManager.getSilentBeforeMinute(),
                        DateFormat.is24HourFormat(getActivity())).show();
            }
        });

        silentAfterLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                TimePickerDialog.OnTimeSetListener listener = new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker view, int hourOfDay, int minute) {
                        settingsManager.setSilentAfter(hourOfDay, minute);
                        silentAfterTextView.setText(format(hourOfDay, minute));
                    }
                };

                new TimePickerDialog(
                        getActivity(),
                        listener,
                        settingsManager.getSilentAfterHour(),
                        settingsManager.getSilentAfterMinute(),
                        DateFormat.is24HourFormat(getActivity())).show();
            }
        });

        silentCheckbox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                settingsManager.setSilentAfterHours(isChecked);
            }
        });

        return view;
    }

    private static String format(int hour, int minute) {
        int hourToDisplay = hour % 12;
        return String.format("%d:%02d %s", hourToDisplay, minute, hour > 12 ? "PM" : "AM");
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
        menu.findItem(R.id.remove).setVisible(false);
    }

}
