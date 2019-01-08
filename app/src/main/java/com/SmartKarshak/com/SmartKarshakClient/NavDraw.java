package com.SmartKarshak.com.SmartKarshakClient;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.support.design.widget.NavigationView;
import android.support.v4.view.GravityCompat;
import android.support.v4.widget.DrawerLayout;
import android.support.v7.app.ActionBarDrawerToggle;
import android.support.v7.app.AppCompatActivity;
import android.support.v7.widget.Toolbar;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;

/**
 * Created by Raghavendra on 2/21/2018.
 */

public class NavDraw extends AppCompatActivity {
    public int numOfRegMotors = 0;
    SharedPreferences MotorsConfig;
    JSONArray SysConfArray = new JSONArray();
    Toolbar toolbar;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

     //   getSupportActionBar().setDisplayShowHomeEnabled(true);
    //    getSupportActionBar().setLogo(R.mipmap.ic_launcher_foreground);
    //    getSupportActionBar().setDisplayUseLogoEnabled(true);

    //    CreateDrawerMenu();
        toolbar = findViewById(R.id.toolbar);
    }
    private void StartTest()
    {
        numOfRegMotors = 0;
        MotorsConfig = getSharedPreferences(getString(R.string.SysConf),Context.MODE_PRIVATE);
        try {
            SysConfArray = new JSONArray(MotorsConfig.getString(getString(R.string.MotorsInfo),""));
            numOfRegMotors = SysConfArray.length();
        }
        catch (Exception e)
        {
            numOfRegMotors = 0;
        }
        if(numOfRegMotors>0)
        {
            Intent MotorActivity = new Intent(NavDraw.this, MotorClass.class);
            try {
                String M_SysConf = SysConfArray.getJSONObject(0).toString();
                Bundle extras = new Bundle();
                extras.putString("M_SysConf", M_SysConf);
                MotorActivity.putExtras(extras);
                startActivity(MotorActivity);
                MotorActivity.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            }catch (Exception e)
            {

            }
            Intent SmartKarsh;
            SmartKarsh = new Intent(this,SmartKarshak.class);
            if(!isMyServiceRunning(SmartKarshak.class))
                startService(SmartKarsh);

        }
    }
    private boolean isMyServiceRunning(Class<?> serviceClass) {
        ActivityManager manager = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        for (ActivityManager.RunningServiceInfo service : manager.getRunningServices(Integer.MAX_VALUE)) {
            if (serviceClass.getName().equals(service.service.getClassName())) {
                return true;
            }
        }
        return false;
    }
    private void CreateOptionsMenu()
    {
        setSupportActionBar(toolbar);
    }
    private void CreateDrawerMenu()
    {
        int cnt;
        final DrawerLayout drawer = findViewById(R.id.drawer_layout);


        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawer, toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        drawer.addDrawerListener(toggle);
        toggle.syncState();
        final NavigationView navigationView = findViewById(R.id.nav_view);
        MotorsConfig = getSharedPreferences(getString(R.string.SysConf),Context.MODE_PRIVATE);
        try {
            SysConfArray = new JSONArray(MotorsConfig.getString(getString(R.string.MotorsInfo),""));
            numOfRegMotors = SysConfArray.length();
        }
        catch (Exception e)
        {
            numOfRegMotors = 0;
        }
        navigationView.setNavigationItemSelectedListener(new NavigationView.OnNavigationItemSelectedListener() {
                    @Override
                    public boolean onNavigationItemSelected(MenuItem menuItem) {
                        // set item as selected to persist highlight
                        menuItem.setChecked(true);
                        // close drawer when item is tapped
                        drawer.closeDrawers();
                        Intent MotorActivity = new Intent(NavDraw.this, MotorClass.class);
                            Bundle extras = new Bundle();
                          //  int itemnum = menuItem.getItemId();
                            try
                            {
                                for(int cnt = 0;cnt<SysConfArray.length();cnt++) {
                                    JSONObject jsontemp = new JSONObject(SysConfArray.getString(cnt));
                                    if(menuItem.toString().equals(jsontemp.getString("MotorName"))) {
                                        String M_SysConf = SysConfArray.getString(cnt).toString();
                                        extras.putString("M_SysConf", M_SysConf);
                                        MotorActivity.putExtras(extras);
                                        startActivity(MotorActivity);
                                        MotorActivity.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                                        break;
                                    }
                                }
                            }
                            catch (Exception e)
                            {
                                Toast.makeText(getApplicationContext(),"Some error in the Registed device",Toast.LENGTH_LONG).show();
                            }


                        //menuItem.getItemId();
                        return true;
                    }
                });
        Menu menu = navigationView.getMenu();

        menu.clear();   //clear previous Menu Items
        if(numOfRegMotors > 0) {
            for (cnt = 0; cnt < SysConfArray.length(); cnt++) {
                try {
                    JSONObject SysConfData = SysConfArray.getJSONObject(cnt);
                    menu.add(SysConfData.getString("MotorName"));
                } catch (Exception e) {
                    numOfRegMotors = 0;
                }

            }
        }
    }
    @Override
    public void onResume()
    {
        super.onResume();
        StartTest();    //method to test  whether any motor is registered if so go to first motor page
        CreateOptionsMenu();
     //   CreateDrawerMenu();
    }
    @Override
    public void onBackPressed() {
        DrawerLayout drawer = findViewById(R.id.drawer_layout);
        if (drawer.isDrawerOpen(GravityCompat.START)) {
            drawer.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Inflate the menu; this adds items to the action bar if it is present.
        getMenuInflater().inflate(R.menu.menu, menu);
        return true;
    }
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch(item.getItemId()) {
            case R.id.sysSettings:
                Intent settingsIntent = new Intent(this,SettingsActivitySystem.class);
                startActivity(settingsIntent);
                settingsIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                break;
            case R.id.usrSettings:
                Intent usersettingsIntent = new Intent(this,UserSettings.class);
                startActivity(usersettingsIntent);
                usersettingsIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                break;
            case R.id.about:
                Intent aboutIntent = new Intent(this,About.class);
                startActivity(aboutIntent);
                aboutIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                break;
        }
        return super.onOptionsItemSelected(item);
    }

    public void onNavOptionSelected()
    {
        Intent MotorActivity = new Intent(this,MotorClass.class);
        startActivity(MotorActivity);
    }

}
