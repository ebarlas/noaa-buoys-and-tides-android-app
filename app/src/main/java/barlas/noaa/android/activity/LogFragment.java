package barlas.noaa.android.activity;

import android.os.Bundle;
import android.support.v4.app.Fragment;
import android.text.TextUtils;
import android.text.method.ScrollingMovementMethod;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.FrameLayout.LayoutParams;
import android.widget.TextView;

import barlas.noaa.R;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;

public class LogFragment extends Fragment {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        Logger logger = ((LoggerLocator)getActivity().getApplication()).logger();

        LayoutParams params = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
        int margin = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 8, getResources().getDisplayMetrics());
        params.setMargins(margin, margin, margin, margin);

        TextView v = new TextView(getActivity());
        v.setLayoutParams(params);
        v.setVerticalScrollBarEnabled(true);
        v.setMovementMethod(new ScrollingMovementMethod());
        v.setBackgroundResource(R.drawable.background_card);
        v.setText(TextUtils.join("\n", logger.logs()));
        v.setTextSize(10);

        int padding = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 2, getResources().getDisplayMetrics());
        v.setPadding(padding, padding, padding, padding);

        FrameLayout fl = new FrameLayout(getActivity());
        fl.setLayoutParams(params);
        fl.addView(v);
        return fl;
    }

}