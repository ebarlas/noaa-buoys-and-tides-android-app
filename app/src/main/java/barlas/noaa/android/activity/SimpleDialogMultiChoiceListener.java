package barlas.noaa.android.activity;

import android.content.DialogInterface;

import java.util.HashSet;
import java.util.Set;

public class SimpleDialogMultiChoiceListener implements DialogInterface.OnMultiChoiceClickListener {
    private final Set<Integer> selected;

    public SimpleDialogMultiChoiceListener() {
        selected = new HashSet<>();
    }

    public SimpleDialogMultiChoiceListener(Set<Integer> selected) {
        this.selected = selected;
    }

    @Override
    public void onClick(DialogInterface dialog, int which, boolean isChecked) {
        if (isChecked) {
            selected.add(which);
        } else {
            selected.remove(which);
        }
    }

    public Set<Integer> selected() {
        return selected;
    }
}
