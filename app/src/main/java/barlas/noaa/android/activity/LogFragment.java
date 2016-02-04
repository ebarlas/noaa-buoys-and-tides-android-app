package barlas.noaa.android.activity;

import android.support.v4.app.Fragment;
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
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;

public class LogFragment extends Fragment {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        super.onCreateView(inflater, container, savedInstanceState);

        Logger logger = ((LoggerLocator)getActivity().getApplication()).logger();

        View layout = inflater.inflate(R.layout.fragment_log, null);
        ListView listView = (ListView) layout.findViewById(R.id.list_log);
        List<String> logs = logger.logs();
        listView.setAdapter(new LogsAdapter(logs));
        listView.setSelection(logs.size() - 1);

        return layout;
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

    class LogsAdapter extends ArrayAdapter<String> {
        final List<String> logs;

        LogsAdapter(List<String> logs) {
            super(getActivity(), R.layout.listitem_log, logs);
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