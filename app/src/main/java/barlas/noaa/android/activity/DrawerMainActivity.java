package barlas.noaa.android.activity;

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

public class DrawerMainActivity extends AppCompatActivity {

    private static final String EXTRA_TYPE = "type";

    enum Type {
        BUOY, TIDE, ALERT, LOG
    }

    NavigationView navView;
    DrawerLayout drawerLayout;
    ActionBarDrawerToggle drawerToggle;
    Type type;
    Type nextType;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_drawer);

        initInstances();

        String type = getIntent().getStringExtra(EXTRA_TYPE);
        if (type == null && savedInstanceState != null) {
            type = savedInstanceState.getString(EXTRA_TYPE);
        }

        setState(type != null ? Type.valueOf(type) : Type.BUOY);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(EXTRA_TYPE, type.name());
    }

    private void setState(Type type) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        this.type = type;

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
            fragment = new BuoyAlertFragment();
            navView.setCheckedItem(R.id.nav_alerts);
        } else {
            title = "Log";
            fragment = new LogFragment();
            navView.setCheckedItem(R.id.nav_log);
        }

        fragmentManager.beginTransaction().replace(R.id.content_frame, fragment).commit();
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
                } else {
                    nextType = Type.LOG;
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
                setState(nextType);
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
