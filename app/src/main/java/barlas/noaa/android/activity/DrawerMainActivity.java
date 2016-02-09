package barlas.noaa.android.activity;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.support.design.widget.NavigationView;
import android.support.v4.app.Fragment;
import android.support.v4.app.FragmentManager;
import android.support.v4.widget.DrawerLayout;
import android.support.v7.app.ActionBarDrawerToggle;
import android.support.v7.app.AppCompatActivity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import barlas.noaa.R;
import barlas.noaa.logger.Logger;
import barlas.noaa.logger.LoggerLocator;

public class DrawerMainActivity extends AppCompatActivity {

    private static final String EXTRA_TYPE = "type";
    private static final String EXTRA_ALERT_TYPE = "alerttype";

    enum Type {
        BUOY, TIDE, ALERT, LOG, SETTINGS
    }

    enum AlertType {
        BUOY, TIDE
    }

    private Logger logger;
    private NavigationView navView;
    private DrawerLayout drawerLayout;
    private ActionBarDrawerToggle drawerToggle;
    private Type type;
    private Type nextType;
    private AlertType alertType;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_drawer);

        logger = ((LoggerLocator) getApplication()).logger();

        initInstances();

        String type = getIntent().getStringExtra(EXTRA_TYPE);
        if (type == null && savedInstanceState != null) {
            type = savedInstanceState.getString(EXTRA_TYPE);
        }

        String alertType = getIntent().getStringExtra(EXTRA_ALERT_TYPE);
        if (alertType == null && savedInstanceState != null) {
            alertType = savedInstanceState.getString(EXTRA_ALERT_TYPE);
        }

        Type t = type != null ? Type.valueOf(type) : Type.BUOY;
        AlertType at = alertType != null ? AlertType.valueOf(alertType) : AlertType.BUOY;
        setState(t, at);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(EXTRA_TYPE, type.name());
        outState.putString(EXTRA_ALERT_TYPE, findAlertType().name());
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        // unfortunate handling for alert fragment, due to sub-fragments
        // http://stackoverflow.com/questions/28496682/onactivityresult-not-call-in-the-fragment
        Fragment fragment = getAlertFragment();
        if (fragment != null) {
            logger.info("[main activity] dispatching to alert fragment onActivityResult");
            fragment.onActivityResult(requestCode, resultCode, data);
        } else {
            logger.info("[main activity] alert fragment not found, dispatching to default handler for onActivityResult");
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    private AlertType findAlertType() {
        AlertFragment fragment = getAlertFragment();
        return fragment == null ? AlertType.BUOY : (fragment.showingBuoyTab() ? AlertType.BUOY : AlertType.TIDE);
    }

    private AlertFragment getAlertFragment() {
        return (AlertFragment) getSupportFragmentManager().findFragmentByTag(Type.ALERT.name());
    }

    private void setState(Type type, AlertType alertType) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        this.type = type;
        this.alertType = alertType;

        String title;
        Fragment fragment;
        if (type == Type.BUOY) {
            title = "Buoys";
            fragment = new BuoyFragment();
            navView.setCheckedItem(R.id.nav_buoys);
        } else if (type == Type.TIDE) {
            title = "Tides";
            fragment = new TideFragment();
            navView.setCheckedItem(R.id.nav_tides);
        } else if (type == Type.ALERT) {
            title = "Alerts";
            fragment = AlertFragment.newInstance(alertType == AlertType.BUOY);
            navView.setCheckedItem(R.id.nav_alerts);
        } else if (type == Type.LOG) {
            title = "Log";
            fragment = new LogFragment();
            navView.setCheckedItem(R.id.nav_log);
        } else {
            title = "Settings";
            fragment = new SettingsFragment();
            navView.setCheckedItem(R.id.nav_settings);
        }

        fragmentManager.beginTransaction().replace(R.id.content_frame, fragment, type.name()).commit();
        getSupportActionBar().setTitle(title);
    }

    private void initInstances() {
        drawerLayout = (DrawerLayout) findViewById(R.id.drawerLayout);
        drawerToggle = new MyDrawerListener();
        drawerLayout.setDrawerListener(drawerToggle);

        navView = (NavigationView) findViewById(R.id.nav_view);
        navView.setNavigationItemSelectedListener(new NavigationView.OnNavigationItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(MenuItem item) {
                drawerLayout.closeDrawers();

                if (item.getItemId() == R.id.nav_buoys) {
                    nextType = Type.BUOY;
                } else if (item.getItemId() == R.id.nav_tides) {
                    nextType = Type.TIDE;
                } else if (item.getItemId() == R.id.nav_alerts) {
                    nextType = Type.ALERT;
                } else if (item.getItemId() == R.id.nav_log) {
                    nextType = Type.LOG;
                } else {
                    nextType = Type.SETTINGS;
                }

                return true;
            }
        });

        getSupportActionBar().setDisplayShowTitleEnabled(true);
        getSupportActionBar().setHomeButtonEnabled(true);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
    }

    class MyDrawerListener extends ActionBarDrawerToggle {
        MyDrawerListener() {
            super(DrawerMainActivity.this, drawerLayout, R.string.hello_world, R.string.hello_world);
        }

        @Override
        public void onDrawerClosed(View drawerView) {
            super.onDrawerClosed(drawerView);

            if (nextType != null && nextType != type) {
                setState(nextType, alertType);
                nextType = null;
            }
        }
    }

    @Override
    public void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        drawerToggle.syncState();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        drawerToggle.onConfigurationChanged(newConfig);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (drawerToggle.onOptionsItemSelected(item)) {
            return true;
        }

        return super.onOptionsItemSelected(item);
    }


}
