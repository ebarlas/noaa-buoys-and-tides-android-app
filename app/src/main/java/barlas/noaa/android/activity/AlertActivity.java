package barlas.noaa.android.activity;

import android.os.Bundle;
import android.support.design.widget.TabLayout;
import android.support.v4.app.Fragment;
import android.support.v4.app.FragmentManager;
import android.support.v4.app.FragmentPagerAdapter;
import android.support.v4.view.ViewPager;

import barlas.noaa.R;

public class AlertActivity extends DrawerMainActivity {

    private static final String TITLES[] = new String[] { "Buoys", "Tides" };

    private static final String EXTRA_TAB = "tab";

    private ViewPager viewPager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alert);
        init(Type.ALERT);

        int tab = 0;
        if (savedInstanceState != null && savedInstanceState.containsKey(EXTRA_TAB)) {
            tab = savedInstanceState.getInt(EXTRA_TAB);
        }

        AlertFragmentPagerAdapter pagerAdapter = new AlertFragmentPagerAdapter(getSupportFragmentManager());

        viewPager = (ViewPager) findViewById(R.id.viewpager);
        viewPager.setAdapter(pagerAdapter);
        viewPager.setCurrentItem(tab);

        TabLayout tabLayout = (TabLayout) findViewById(R.id.sliding_tabs);
        tabLayout.setTabMode(TabLayout.MODE_FIXED);
        tabLayout.setTabGravity(TabLayout.GRAVITY_FILL);
        tabLayout.setupWithViewPager(viewPager);
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(EXTRA_TAB, viewPager.getCurrentItem());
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
