package barlas.noaa.android.activity;

import android.content.Intent;
import android.os.Bundle;
import android.support.design.widget.TabLayout;
import android.support.v4.app.Fragment;
import android.support.v4.app.FragmentManager;
import android.support.v4.app.FragmentPagerAdapter;
import android.support.v4.view.ViewPager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import barlas.noaa.R;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;

public class AlertFragment extends Fragment {

    private static final String TITLES[] = new String[] { "Buoys", "Tides" };

    private static final String EXTRA_BUOY_TAB = "buoytab";

    private ViewPager viewPager;
    private Logger logger;

    public static AlertFragment newInstance(boolean showBuoyTab) {
        AlertFragment f = new AlertFragment();
        Bundle bdl = new Bundle();
        bdl.putBoolean(EXTRA_BUOY_TAB, showBuoyTab);
        f.setArguments(bdl);
        return f;
    }

    public boolean showingBuoyTab() {
        return viewPager.getCurrentItem() == 0;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_alert, null);

        logger = ((LoggerLocator) getActivity().getApplication()).logger();

        boolean buoy = getArguments().getBoolean(EXTRA_BUOY_TAB, true);

        AlertFragmentPagerAdapter pagerAdapter = new AlertFragmentPagerAdapter(getChildFragmentManager());

        viewPager = (ViewPager) view.findViewById(R.id.viewpager);
        viewPager.setAdapter(pagerAdapter);
        viewPager.setCurrentItem(buoy ? 0 : 1);

        TabLayout tabLayout = (TabLayout) view.findViewById(R.id.sliding_tabs);
        tabLayout.setTabMode(TabLayout.MODE_FIXED);
        tabLayout.setTabGravity(TabLayout.GRAVITY_FILL);
        tabLayout.setupWithViewPager(viewPager);

        return view;
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putSerializable(EXTRA_BUOY_TAB, viewPager.getCurrentItem() == 0);
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHasOptionsMenu(true);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        int selected = viewPager.getCurrentItem();
        logger.info("[alert fragment] dispatching onActivityResult to child fragment at position [" + selected + "]");
        Fragment fragment = getChildFragmentManager().getFragments().get(selected);
        fragment.onActivityResult(requestCode, resultCode, data);
    }

    class AlertFragmentPagerAdapter extends FragmentPagerAdapter {
        public AlertFragmentPagerAdapter(FragmentManager fm) {
            super(fm);
        }

        @Override
        public int getCount() {
            return TITLES.length;
        }

        @Override
        public Fragment getItem(int position) {
            return position == 0
                    ? new BuoyAlertFragment()
                    : new TideAlertFragment();
        }

        @Override
        public CharSequence getPageTitle(int position) {
            return TITLES[position];
        }
    }
}
