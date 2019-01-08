package com.SmartKarshak.com.SmartKarshakClient;

/**
 * Created by Raghavendra on 2/21/2018.
 */

import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Color;
import android.os.Bundle;
import android.support.design.widget.NavigationView;
import android.support.v4.content.ContextCompat;
import android.support.v4.view.GravityCompat;
import android.support.v4.widget.DrawerLayout;
import android.support.v7.app.ActionBarDrawerToggle;
import android.support.v7.app.AppCompatActivity;
import android.support.v7.widget.Toolbar;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import org.eclipse.paho.android.service.MqttAndroidClient;
import org.eclipse.paho.client.mqttv3.IMqttActionListener;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.IMqttToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.json.JSONObject;

import java.util.Timer;
import java.util.TimerTask;

public class MotorClass extends AppCompatActivity implements TaskDelegate {

    String statusReq;// = "{\"ReqType\" : \"Status\",\"StatPass\" : \"1234\" }";
    String MotorOn; // = "{\"ReqType\" : \"Control\",\"ConPass\" : \"12345\" , \"OnOff\":\"On\" }";
    String MotorOff;// = "{\"ReqType\" : \"Control\",\"ConPass\" : \"12345\", \"OnOff\":\"Off\" }";
    String MotUrl;//   = "srelectronicslab1.ddnsfree.com";
    Integer portnum;
    Integer ColorStart = 0x33b5e5;
    Integer ColorConnect = 0x99cc00;
    Integer ColorNoConnect = 0xcc0000;


    Button btnRefresh;
    ImageView imgview_A,imgview_B,imgview_C;
    Switch swMotor;
    TextView txtVStatus,txtVMotName;
    CheckBox chkBox_AutoEn;

    public ProgressDialog dialog = null;
    SharedPreferences sharedPrefUser;
    TaskDelegate taskDelegate = this;
    Timer activityTimer = new Timer();

    TimerTask activityTimerTask;

    String M_SysConf,M_UserConf;
    public final String SysConf = "SysConf";
    public int numOfRegMotors = 0;
    SharedPreferences MotorsConfig;
    JSONArray SysConfArray = new JSONArray();

    String MotorNum,MotorName;        //will get from calling activity

    String MqttServer, MqttServerUrl, MqttUserName, MqttUserPass, MqttClientID,
            MqttSubTopic,MqttPubTopic,DevSerialNum,TCPPortNum;

    Integer MqttQoS;
    //Boolean MqttSocket = true;
    Boolean MqttStatusRecvd;

    MqttAndroidClient SmartKarshakMqttClient;
    JSONObject M_SysConfData = new JSONObject();
    Toolbar toolbar;
    /*
    public MotorClass(String MotorConf,String UserConf)
    {
        M_SysConf = MotorConf;
        M_UserConf = UserConf;
    } */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_motor);
      //  InitActivity();
   }

    private void InitActivity()
    {
        Intent thisactivity = getIntent();
        Bundle bundle = thisactivity.getExtras();
        M_SysConf = bundle.getString("M_SysConf");
        M_UserConf = bundle.getString("M_UserConf");
        toolbar = findViewById(R.id.toolbar);
        CreateOptionsMenu();
        CreateDrawerMenu();
        btnRefresh = (Button) findViewById(R.id.btnRefresh);
        imgview_A = (ImageView)findViewById(R.id.imgview_PhA) ;
        imgview_B = (ImageView)findViewById(R.id.imgview_PhB);
        imgview_C = (ImageView)findViewById(R.id.imgview_PhC);
        swMotor = (Switch)findViewById(R.id.swMotor);
        txtVMotName = (TextView)findViewById(R.id.txtVMotName);
        txtVStatus = (TextView)findViewById(R.id.txtVStatus);
        chkBox_AutoEn = (CheckBox)findViewById(R.id.chkBox_AutoEn);



/*
        try {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setLogo(R.mipmap.ic_launcher_foreground);
            getSupportActionBar().setDisplayUseLogoEnabled(true);
        }catch (Exception e)
        {

        }
*/
        try {
            M_SysConfData = new JSONObject(M_SysConf);
            MotorName = M_SysConfData.getString("MotorName");
            txtVMotName.setText(MotorName);
        }catch (Exception e)
        {
            txtVMotName.setText("Some Error in Configuration");
        }


        //Set tool bar color based on the Motor Selected
    //    String s = String.format("%s_Color",M_SysConf);
        /*
        //first get identifier
        int colorString = this.getResources().getIdentifier(String.format("%s_Color",M_SysConf),"color",this.getPackageName());
        //get color value from identifier
        toolbar.setBackgroundColor(getResources().getColor(colorString));
        */
    }
    private int findMotorItemNum()
    {
        int cnt = 0;
        MotorsConfig = getSharedPreferences(getString(R.string.SysConf),Context.MODE_PRIVATE);
        try {
            SysConfArray = new JSONArray(MotorsConfig.getString(getString(R.string.MotorsInfo),""));
            numOfRegMotors = SysConfArray.length();
        }
        catch (Exception e)
        {
          //  numOfRegMotors = 0;
        }
        try {
            M_SysConfData = new JSONObject(M_SysConf);
            MotorName = M_SysConfData.getString("MotorName");
        //    txtVMotName.setText(MotorName);
        }catch (Exception e)
        {
            txtVMotName.setText("Some Error in Configuration");
        }
        for (cnt = 0; cnt < SysConfArray.length(); cnt++) {
            try {
                JSONObject SysConfData = SysConfArray.getJSONObject(cnt);
                if(SysConfData.getString("MotorName").equals(MotorName))
                    break;
            } catch (Exception e) {
                numOfRegMotors = 0;
            }
        }
        return cnt;
    }
    private void CreateOptionsMenu()
    {
        setSupportActionBar(toolbar);
      //  String colorString = String.format("R.color.M%1d_Color",findMotorItemNum());

        toolbar.setBackgroundColor(getResources().getColor(R.color.M0_Color+findMotorItemNum()%10));
    }
    private void CreateDrawerMenu()
    {
        int cnt;

        MotorsConfig = getSharedPreferences(getString(R.string.SysConf),Context.MODE_PRIVATE);
        try {
            SysConfArray = new JSONArray(MotorsConfig.getString(getString(R.string.MotorsInfo),""));
            numOfRegMotors = SysConfArray.length();
        }
        catch (Exception e)
        {
            numOfRegMotors = 0;
        }
        if(numOfRegMotors == 0)
        {
            Intent startMainAcitivity = new Intent(MotorClass.this,MainActivity.class);
            startActivity(startMainAcitivity);
        }
        if(numOfRegMotors>1) {
            final DrawerLayout drawer = findViewById(R.id.drawer_layout);
            ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                    this, drawer, toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close);
            drawer.addDrawerListener(toggle);
            toggle.syncState();
            final NavigationView navigationView = findViewById(R.id.nav_view);
            navigationView.setNavigationItemSelectedListener(new NavigationView.OnNavigationItemSelectedListener() {
                @Override
                public boolean onNavigationItemSelected(MenuItem menuItem) {
                    // set item as selected to persist highlight
                    menuItem.setChecked(true);
                    // close drawer when item is tapped
                    drawer.closeDrawers();
                    Intent MotorActivity = new Intent(MotorClass.this, MotorClass.class);
                    Bundle extras = new Bundle();
                    //  int itemnum = menuItem.getItemId();
                    try {
                        for (int cnt = 0; cnt < SysConfArray.length(); cnt++) {
                            JSONObject jsontemp = new JSONObject(SysConfArray.getString(cnt));
                            if (menuItem.toString().equals(jsontemp.getString("MotorName"))) {
                                String M_SysConf = SysConfArray.getString(cnt).toString();
                                extras.putString("M_SysConf", M_SysConf);
                                MotorActivity.putExtras(extras);
                                startActivity(MotorActivity);
                                MotorActivity.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                                break;
                            }
                        }
                    } catch (Exception e) {
                        Toast.makeText(getApplicationContext(), "Some error in the Registed device", Toast.LENGTH_LONG).show();
                    }


                    //menuItem.getItemId();
                    return true;
                }
            });
            Menu menu = navigationView.getMenu();

            menu.clear();   //clear previous Menu Items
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
    public void onBackPressed() {
        DrawerLayout drawer = (DrawerLayout) findViewById(R.id.drawer_layout);
        if (drawer.isDrawerOpen(GravityCompat.START)) {
            drawer.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }
    @Override
    protected void onResume()
    {
        super.onResume();
        //  activityTimer.schedule(activityTimerTask,1000,10000);
     //   sharedPrefSys = getSharedPreferences(M_SysConf, Context.MODE_PRIVATE);
       // if((!M_SysConfData.getString("PrimDomain","").equals(""))||(!sharedPrefSys.getString("SecDomain","").equals("")))
            appInit();
      //  else
      //      Toast.makeText(getApplicationContext(),"Please configure the system settings..",Toast.LENGTH_LONG).show();

    }
    @Override
    protected void onPause()
    {
        try {
            activityTimerTask.cancel();
            activityTimer.purge();
            activityTimer.cancel();
        }catch (Exception e) {
        }
        try {
            SmartKarshakMqttClient.unsubscribe(MqttSubTopic);
            SmartKarshakMqttClient.close();
            SmartKarshakMqttClient.disconnect();
            SmartKarshakMqttClient.unregisterResources();
        }catch (Exception e){
        }
        super.onPause();
    }
    @Override
    protected void onStop()
    {
        try {
            activityTimerTask.cancel();
            activityTimer.purge();
            activityTimer.cancel();
        }catch (Exception e) {
        }
        try {
            SmartKarshakMqttClient.unsubscribe(MqttSubTopic);
            SmartKarshakMqttClient.close();
            SmartKarshakMqttClient.disconnect();
            SmartKarshakMqttClient.unregisterResources();

        }catch (Exception e){
        }
        super.onStop();
    }

    @Override
    protected void onDestroy()
    {
        try {
            activityTimerTask.cancel();
            activityTimer.purge();
            activityTimer.cancel();
        }catch (Exception e) {
        }
        try {
            SmartKarshakMqttClient.unsubscribe(MqttSubTopic);
            SmartKarshakMqttClient.close();
            SmartKarshakMqttClient.disconnect();
            SmartKarshakMqttClient.unregisterResources();
        }catch (Exception e){
        }
        super.onDestroy();
    }

    public void btnRefresh(View view)
    {
        try
        {
            MqttMessage message = new MqttMessage(statusReq.getBytes("UTF-8"));
            message.setQos(MqttQoS);
            SmartKarshakMqttClient.publish(MqttPubTopic,message);
        }
        catch (Exception e)
        {
            Toast.makeText(getApplicationContext(), "Failed to publish", Toast.LENGTH_SHORT).show();
        }
        dialog.show();
    }

    public void swOnClick(View view)
    {
        if(swMotor.isChecked())
        {
            dialog.show();

                try {
                    MqttMessage message = new MqttMessage(MotorOn.getBytes("UTF-8"));
                    message.setQos(MqttQoS);
                    SmartKarshakMqttClient.publish(MqttPubTopic, message);
                    MqttStatusRecvd = false;
                } catch (MqttException e) {
                    Toast.makeText(getApplicationContext(), "Failed to publish", Toast.LENGTH_SHORT).show();
                } catch (Exception e){

                }


        }
        else if(!swMotor.isChecked())
        {
            dialog.show();
            try {
                MqttMessage message = new MqttMessage(MotorOff.getBytes("UTF-8"));
                message.setQos(MqttQoS);
                SmartKarshakMqttClient.publish(MqttPubTopic, message);
                MqttStatusRecvd = false;
            } catch (MqttException e) {
                Toast.makeText(getApplicationContext(), "Failed to publish", Toast.LENGTH_SHORT).show();
            }
                catch (Exception e){

                }
        }
    }

    public void chkBox_AutoEn_OnClick(View v)
    {
        SharedPreferences.Editor UserSettingsEditor = sharedPrefUser.edit();
        if(chkBox_AutoEn.isChecked())
        {
            UserSettingsEditor.putBoolean("AutoEn",true);
            UserSettingsEditor.commit();
            Toast.makeText(getApplicationContext(),"Auto Start Enabled",Toast.LENGTH_LONG).show();
        }
        else
        {
            UserSettingsEditor.putBoolean("AutoEn",false);
            UserSettingsEditor.apply();
            Toast.makeText(getApplicationContext(),"Auto Start Disabled",Toast.LENGTH_LONG).show();
        }
    }

    private void appInit()
    {
        MqttQoS = 1;
        dialog = new ProgressDialog(this);
        dialog.setProgressStyle(ProgressDialog.STYLE_SPINNER);
        dialog.setMessage("Please Wait while connecting....");
        dialog.setIndeterminate(true);
        dialog.setCanceledOnTouchOutside(false);
        InitActivity();
        try {
            DevSerialNum = M_SysConfData.getString("SerialNum");
            MqttServer = M_SysConfData.getString("MqttServer");
            TCPPortNum = M_SysConfData.getString("TCPPortNum");
            MqttServerUrl = "tcp://" + MqttServer + ":" + TCPPortNum;
            MqttClientID = DevSerialNum + "_AppAct";
            MqttSubTopic = DevSerialNum + "_Info";
            MqttPubTopic = DevSerialNum + "_Con";
            MqttUserName = M_SysConfData.getString("MqttUserName");
            MqttUserPass = M_SysConfData.getString("MqttUserPass");
        }
        catch (Exception e)
        {
            Toast.makeText(getApplicationContext(),"Error In Configuration please Register your device again...",Toast.LENGTH_LONG).show();
        }
        sharedPrefUser = getSharedPreferences(MotorName,Context.MODE_PRIVATE);
        StartMqtt();
        StartApp();
    }
    private void StartApp()
    {
        dialog = new ProgressDialog(this);
        dialog.setProgressStyle(ProgressDialog.STYLE_SPINNER);
        dialog.setMessage("Please Wait while connecting....");
        dialog.setIndeterminate(true);
        dialog.setCanceledOnTouchOutside(false);

        try
        {
            JSONObject jsonrefresh = new JSONObject();
            jsonrefresh.put("ReqType","Status");
            jsonrefresh.put("StatPass",M_SysConfData.getString("StatPass"));
            statusReq = jsonrefresh.toString();
        }catch (Exception e)
        {

        }
        try
        {
            JSONObject jsonMotOn = new JSONObject();
            jsonMotOn.put("ReqType","Control");
            jsonMotOn.put("ConPass",M_SysConfData.getString("ConPass"));
            jsonMotOn.put("OnOff","On");
            MotorOn = jsonMotOn.toString();
        }catch (Exception e)
        {

        }
        try
        {
            JSONObject jsonMotOff = new JSONObject();
            jsonMotOff.put("ReqType","Control");
            jsonMotOff.put("ConPass",M_SysConfData.getString("ConPass"));
            jsonMotOff.put("OnOff","Off");
            MotorOff = jsonMotOff.toString();
        }
        catch (Exception e)
        {

        }
        try {
            activityTimer = new Timer();
            activityTimerTask = new TimerTask() {
                @Override
                public void run() {

                        try {
                            if(!MqttStatusRecvd) {
                                runOnUiThread(new Runnable() {

                                    @Override
                                    public void run() {
                                        txtVStatus.setBackgroundColor(Color.RED);
                                        txtVStatus.setText("Failed to Connect Motor...");
                                    }

                                });
                            }
                            MqttMessage message = new MqttMessage(statusReq.getBytes("UTF-8"));
                            SmartKarshakMqttClient.publish(MqttPubTopic,message);
                            MqttStatusRecvd = false;
                        }
                        catch (Exception e) {

                        }
                }
            };
            activityTimer.scheduleAtFixedRate(activityTimerTask, 5000, 10000);
        } catch (Exception e) {
            //   Toast.makeText(getApplicationContext(), e.toString(), Toast.LENGTH_LONG);
        }
        Intent SmartKarsh;
        SmartKarsh = new Intent(this,SmartKarshak.class);
     //   if(!isMyServiceRunning(SmartKarshak.class))
       //     startService(SmartKarsh);
        txtVStatus.setBackgroundColor(Color.GRAY);
        //Set check Box Status read from previous settings.
        chkBox_AutoEn.setEnabled(false);
        try {
            if (sharedPrefUser.getBoolean("AutoEn", false) == true)
                chkBox_AutoEn.setChecked(true);
            else
                chkBox_AutoEn.setChecked(false);
        }catch (Exception e)
        {

        }
        chkBox_AutoEn.setEnabled(true);

    }
    public void StartMqtt()
    {
        SmartKarshakMqttClient = new MqttAndroidClient(this.getApplicationContext(),
                MqttServerUrl,MqttClientID);
        MqttConnectOptions mqttOptions = new MqttConnectOptions();
        mqttOptions.setMqttVersion(MqttConnectOptions.MQTT_VERSION_3_1);
        mqttOptions.setUserName(MqttUserName);
        mqttOptions.setPassword(MqttUserPass.toCharArray());
        mqttOptions.setCleanSession(false);

        MqttStatusRecvd = false;

        try
        {
            IMqttToken ConnectToken = SmartKarshakMqttClient.connect(mqttOptions);
            ConnectToken.setActionCallback(new IMqttActionListener() {
                @Override
                public void onSuccess(IMqttToken asyncActionToken) {
                    Toast.makeText(getApplicationContext(),"Connected to server",Toast.LENGTH_SHORT).show();
                    try{
                        IMqttToken SubToken = SmartKarshakMqttClient.subscribe(MqttSubTopic,1);
                        SubToken.setActionCallback(new IMqttActionListener() {
                            @Override
                            public void onSuccess(IMqttToken asyncActionToken) {
                                Toast.makeText(getApplicationContext(),"Subscribed to Topic...",Toast.LENGTH_SHORT).show();
                            }

                            @Override
                            public void onFailure(IMqttToken asyncActionToken, Throwable exception) {
                                Toast.makeText(getApplicationContext(),"Failed to Subscribe...",Toast.LENGTH_SHORT).show();
                            }
                        });
                    } catch (Exception e){
                        String s = e.toString();
                    }
                }

                @Override
                public void onFailure(IMqttToken asyncActionToken, Throwable exception) {
                    Toast.makeText(getApplicationContext(),"Failed to Connect Server",Toast.LENGTH_SHORT).show();
                }
            });
        }catch (Exception e){
            String s = e.toString();
        }

        SmartKarshakMqttClient.setCallback(new MqttCallbackExtended() {
            @Override
            public void connectComplete(boolean reconnect, String serverURI) {

            }

            @Override
            public void connectionLost(Throwable cause) {
                //    txtVStatus.setBackgroundColor(Color.RED);
                //    txtVStatus.setText("Failed to Connect Motor...");
            }

            @Override
            public void messageArrived(String topic, MqttMessage message) throws Exception {
                MqttStatusRecvd = true;
                OnStatusUpdate(message.toString());
            }

            @Override
            public void deliveryComplete(IMqttDeliveryToken token) {

            }
        });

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
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Inflate the menu; this adds items to the action bar if it is present.
        getMenuInflater().inflate(R.menu.menumotor, menu);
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
            case R.id.Delete:
                AlertDialog.Builder DelConfirm = new AlertDialog.Builder(this);
                DelConfirm.setTitle("Delecte Confirmation");
                DelConfirm.setMessage("Are you sure to delete "+MotorName+" ?");
                DelConfirm.setPositiveButton("Yes", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        MotorsConfig = getSharedPreferences(getString(R.string.SysConf),Context.MODE_PRIVATE);
                        try {
                            SysConfArray = new JSONArray(MotorsConfig.getString(getString(R.string.MotorsInfo),""));
                            numOfRegMotors = SysConfArray.length();
                        }
                        catch (Exception e)
                        {
                            Toast.makeText(getApplicationContext(),"Failed to Delete the Motor...",Toast.LENGTH_LONG).show();
                        }
                        for(int cnt = 0;cnt<SysConfArray.length();cnt++) {
                            try {
                                JSONObject jsontemp = new JSONObject(SysConfArray.getString(cnt));
                                if(jsontemp.getString("MotorName").equals(MotorName)) {
                                    SysConfArray.remove(cnt);
                                    SharedPreferences.Editor editor = MotorsConfig.edit();
                                    editor.putString(getString(R.string.MotorsInfo),SysConfArray.toString());
                                    editor.apply();
                                    RestartService();
                                    Toast.makeText(getApplicationContext(),"Successfully deleted "+MotorName,Toast.LENGTH_LONG).show();
                                    Intent startMainActivity = new Intent(MotorClass.this,MainActivity.class);
                                    startActivity(startMainActivity);
                                    break;
                                }

                            }catch (Exception e){
                                Toast.makeText(getApplicationContext(),"Failed to Delete the Motor...",Toast.LENGTH_LONG).show();
                                break;
                            }


                            }
                    }
                });
                DelConfirm.setNegativeButton("No", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {

                    }
                });
                DelConfirm.show();
                break;
            case R.id.about:
                Intent aboutIntent = new Intent(this,About.class);
                startActivity(aboutIntent);
                aboutIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                break;
        }
        return super.onOptionsItemSelected(item);
    }
    @Override
    public void OnStatusUpdate(String StatusString)
    {
        dialog.cancel();
        try {
            JSONObject SysStatus = new JSONObject(StatusString);
            if((SysStatus.get("ReqResp").equals("Status"))||(SysStatus.get("ReqResp").equals("Control")))
            {
                if(SysStatus.get("MotStatus").equals("On"))
                {
                    swMotor.setChecked(true);
                }
                else if(SysStatus.get("MotStatus").equals("Updating"))
                {
                    btnRefresh(null);
                }
                else {
                    swMotor.setChecked(false);
                }
                if(SysStatus.get("PhA").equals("On"))
                    imgview_A.setImageResource(R.drawable.ledon);
                else
                    imgview_A.setImageResource(R.drawable.ledoff);

                if(SysStatus.get("PhB").equals("On"))
                    imgview_B.setImageResource(R.drawable.ledon);
                else
                    imgview_B.setImageResource(R.drawable.ledoff);

                if(SysStatus.get("PhC").equals("On"))
                    imgview_C.setImageResource(R.drawable.ledon);
                else
                    imgview_C.setImageResource(R.drawable.ledoff);

                txtVStatus.setBackgroundColor(Color.GREEN);
                txtVStatus.setText("Network Connected..");
            }
        }
        catch (Exception e)
        {
            //       Toast.makeText(getApplicationContext(),"Failed to connect Motor...",Toast.LENGTH_SHORT).show();
            txtVStatus.setBackgroundColor(Color.RED);
            txtVStatus.setText("Network/Password Error...");
        }
    }
    private void RestartService()
    {

        Intent SmartKarsh;
        SmartKarsh = new Intent(this,SmartKarshak.class);
        if(!isMyServiceRunning(SmartKarshak.class))
            startService(SmartKarsh);
        else {
            stopService(SmartKarsh);
            startService(SmartKarsh);
        }

    }

}

