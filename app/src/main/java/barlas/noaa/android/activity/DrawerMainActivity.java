package barlas.noaa.android.activity;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.support.design.widget.NavigationView;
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

    enum Type {
        BUOY, TIDE, ALERT, LOG, SETTINGS
    }

    protected Logger logger;

    private DrawerLayout drawerLayout;
    private ActionBarDrawerToggle drawerToggle;
    private Type type;
    private Type nextType;

    protected void init(Type type) {
        this.type = type;

        logger = ((LoggerLocator) getApplication()).logger();

        drawerLayout = (DrawerLayout) findViewById(R.id.drawerLayout);
        drawerToggle = new DrawerListener();
        drawerLayout.setDrawerListener(drawerToggle);

        NavigationView navView = (NavigationView) findViewById(R.id.nav_view);
        navView.setCheckedItem(getItem(type));
        navView.setNavigationItemSelectedListener(new NavigationView.OnNavigationItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(MenuItem item) {
                drawerLayout.closeDrawers();
                nextType = getType(item.getItemId());
                return true;
            }
        });


        getSupportActionBar().setDisplayShowTitleEnabled(true);
        getSupportActionBar().setHomeButtonEnabled(true);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle(getTitle(type));
    }

    private void startActivity(Type type) {
        startActivity(new Intent(this, getActivityClass(type)));
    }

    private class DrawerListener extends ActionBarDrawerToggle {
        DrawerListener() {
            super(DrawerMainActivity.this, drawerLayout, R.string.hello_world, R.string.hello_world);
        }

        @Override
        public void onDrawerClosed(View drawerView) {
            super.onDrawerClosed(drawerView);

            if (nextType != null && nextType != type) {
                startActivity(nextType);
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

    private static Class<? extends Activity> getActivityClass(Type type) {
        switch (type) {
            case BUOY:
                return BuoyListActivity.class;
            case TIDE:
                return TideListActivity.class;
            case ALERT:
                return AlertActivity.class;
            case LOG:
                return LogActivity.class;
            default:
                return SettingsActivity.class;
        }
    }

    private static int getItem(Type type) {
        switch (type) {
            case BUOY:
                return R.id.nav_buoys;
            case TIDE:
                return R.id.nav_tides;
            case ALERT:
                return R.id.nav_alerts;
            case LOG:
                return R.id.nav_log;
            default:
                return R.id.nav_settings;
        }
    }

    private static String getTitle(Type type) {
        switch (type) {
            case BUOY:
                return "Buoys";
            case TIDE:
                return "Tides";
            case ALERT:
                return "Alerts";
            case LOG:
                return "Log";
            default:
                return "Settings";
        }
    }

    private static Type getType(int item) {
        switch (item) {
            case R.id.nav_buoys:
                return Type.BUOY;
            case R.id.nav_tides:
                return Type.TIDE;
            case R.id.nav_alerts:
                return Type.ALERT;
            case R.id.nav_log:
                return Type.LOG;
            default:
                return Type.SETTINGS;
        }
    }

}
