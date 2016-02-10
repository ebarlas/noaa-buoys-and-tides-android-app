package barlas.noaa.android.activity;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import java.util.List;

import barlas.noaa.R;

public class LogActivity extends DrawerMainActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_log);
        init(Type.LOG);

        ListView listView = (ListView) findViewById(R.id.list_log);
        List<String> logs = logger.logs();
        listView.setAdapter(new LogsAdapter(logs));
        listView.setSelection(logs.size() - 1);
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        super.onPrepareOptionsMenu(menu);
        menu.findItem(R.id.sort).setVisible(false);
        menu.findItem(R.id.remove).setVisible(false);
        return true;
    }

    private class LogsAdapter extends ArrayAdapter<String> {
        final List<String> logs;

        LogsAdapter(List<String> logs) {
            super(LogActivity.this, R.layout.listitem_log, logs);
            this.logs = logs;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            String log = logs.get(position);

            ViewGroup container;
            if (convertView == null) {
                container = (ViewGroup) LayoutInflater.from(getContext()).inflate(R.layout.listitem_log, null);
            } else {
                container = (ViewGroup) convertView;
            }

            TextView textView = (TextView) container.findViewById(R.id.txt_log);
            textView.setText(log);

            return container;
        }

    }

}