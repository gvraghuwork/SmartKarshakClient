package com.SmartKarshak.com.SmartKarshakClient;

import android.app.ActivityManager;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.support.v7.app.AppCompatActivity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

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

//Now successfully running with bitbucket

public class MainActivity extends AppCompatActivity implements TaskDelegate {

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
    TextView txtVStatus;
    CheckBox chkBox_AutoEn;

    String MqttServer, MqttServerUrl, MqttUserName, MqttUserPass, MqttClientID,
            MqttSubTopic,MqttPubTopic,DevSerialNum,TCPPortNum;

    Integer MqttQoS;
    Boolean MqttSocket,MqttStatusRecvd;

    MqttAndroidClient SmartKarshakMqttClient;

    public ProgressDialog dialog = null;
    SharedPreferences sharedPrefSys,sharedPrefUser;
    TaskDelegate taskDelegate = this;
    Timer activityTimer = new Timer();

    TimerTask activityTimerTask;
  //  ActionBar mainActionBar;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnRefresh = (Button) findViewById(R.id.btnRefresh);
        imgview_A = (ImageView)findViewById(R.id.imgview_PhA) ;
        imgview_B = (ImageView)findViewById(R.id.imgview_PhB);
        imgview_C = (ImageView)findViewById(R.id.imgview_PhC);
        swMotor = (Switch)findViewById(R.id.swMotor);
        txtVStatus = (TextView)findViewById(R.id.txtVStatus);
        chkBox_AutoEn = (CheckBox)findViewById(R.id.chkBox_AutoEn);
        getSupportActionBar().setDisplayShowHomeEnabled(true);
        getSupportActionBar().setLogo(R.mipmap.ic_launcher_foreground);
        getSupportActionBar().setDisplayUseLogoEnabled(true);

        sharedPrefSys = getSharedPreferences("SysConf", Context.MODE_PRIVATE);
        sharedPrefUser = getSharedPreferences("UserConf",Context.MODE_PRIVATE);

        MqttSocket = sharedPrefSys.getBoolean("MqttSocket",true);
        if(MqttSocket)
        {
            if((sharedPrefSys.getString("Prim_Server","").equals(""))||
                    (sharedPrefSys.getString("Sec_PortNo","").equals(""))||
                    (sharedPrefSys.getString("SerialNo","").equals("")))
            {
                Toast.makeText(getApplicationContext(),"Please Configure the app...",Toast.LENGTH_LONG).show();
                Intent settingsIntent = new Intent(this,SettingsActivitySystem.class);
                startActivity(settingsIntent);
                settingsIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                try {
                    Thread.sleep(1000);
                }
                catch (Exception e)
                {
                    // Toast.makeText(getApplicationContext(),e.toString(),Toast.LENGTH_LONG);
                }
            }
        }
        else {
            if((sharedPrefSys.getString("Prim_Server","").equals(""))||
                    (sharedPrefSys.getString("Sec_PortNo","").equals("")))
            {
                Toast.makeText(getApplicationContext(),"Please Configure the app...",Toast.LENGTH_LONG).show();
                Intent settingsIntent = new Intent(this,SettingsActivitySystem.class);
                startActivity(settingsIntent);
                settingsIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                try {
                    Thread.sleep(1000);
                }
                catch (Exception e)
                {
                    // Toast.makeText(getApplicationContext(),e.toString(),Toast.LENGTH_LONG);
                }
            }
        }

   //     mainActionBar = getSupportActionBar();
    //    mainActionBar.setIcon(R.drawable.ic_action_name);
    }
    @Override
    protected void onResume()
    {
        super.onResume();
        //  activityTimer.schedule(activityTimerTask,1000,10000);
        if(MqttSocket){
            if ((!sharedPrefSys.getString("Prim_Server", "").equals("")) ||
                    (!sharedPrefSys.getString("Sec_PortNo", "").equals(""))||
                    (!sharedPrefSys.getString("SerialNo","").equals("")))
                appInit();
            else
                Toast.makeText(getApplicationContext(), "Please configure the system settings..", Toast.LENGTH_LONG).show();
        }
        else {
            if ((!sharedPrefSys.getString("Prim_Server", "").equals("")) || (!sharedPrefSys.getString("Sec_PortNo", "").equals("")))
                appInit();
            else
                Toast.makeText(getApplicationContext(), "Please configure the system settings..", Toast.LENGTH_LONG).show();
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
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu,menu);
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

    public void btnRefresh(View view)
    {
        if(MqttSocket)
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
        }
        else {
            Client myClient = new Client(MotUrl, portnum, statusReq, this);
            myClient.execute();
        }
        dialog.show();
    }
    public void swOnClick(View view)
    {
        if(swMotor.isChecked())
        {
            dialog.show();
            if(MqttSocket) {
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
            else
            {
                Client myClient = new Client(MotUrl,portnum,MotorOn,this);
                myClient.execute();
            }
        }
        else if(!swMotor.isChecked())
        {
            dialog.show();
            if(MqttSocket) {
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
            else
            {
                Client myClient = new Client(MotUrl,portnum,MotorOff,this);
                myClient.execute();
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
            UserSettingsEditor.commit();
            Toast.makeText(getApplicationContext(),"Auto Start Disabled",Toast.LENGTH_LONG).show();
        }
    }
    private void appInit()
    {
        MqttQoS = 1;
        if(MqttSocket)  //Mqtt Protocol
        {
            if ((sharedPrefSys.getString("Prim_Server", "").equals("")) ||
                    (sharedPrefSys.getString("Sec_PortNo", "").equals(""))||
                    (sharedPrefSys.getString("SerialNo","").equals(""))) {
                txtVStatus.setText("Error in Configuration....");
                txtVStatus.setBackgroundColor(Color.RED);
            }
            else {
                DevSerialNum = sharedPrefSys.getString("SerialNo", "");
                MqttServer = sharedPrefSys.getString("Prim_Server", "mqtt.smartkarshak.net");
                TCPPortNum = sharedPrefSys.getString("Sec_PortNo", "1883");
                MqttServerUrl = "tcp://" + MqttServer + ":" + TCPPortNum;
                MqttClientID = DevSerialNum + "_AppAct";
                MqttSubTopic = DevSerialNum + "_Info";
                MqttPubTopic = DevSerialNum + "_Con";
                MqttUserName = sharedPrefSys.getString("MqttUserName", "");
                MqttUserPass = sharedPrefSys.getString("MqttUserPass", "");
                StartMqtt();
                StartApp();
            }
        }
        else {
            if ((sharedPrefSys.getString("Prim_Server", "").equals("")) ||
                    (sharedPrefSys.getString("Sec_PortNo", "").equals("")))
            {
                txtVStatus.setText("Error in Configuration....");
                txtVStatus.setBackgroundColor(Color.RED);
            }
            else
            {
                MotUrl = sharedPrefSys.getString("Sec_PortNo", "");
                MotUrl += ".";
                MotUrl += sharedPrefSys.getString("Prim_Server", "");
                portnum = Integer.valueOf(sharedPrefSys.getString("TCPPortNum", "8080"));
                StartApp();
            }
        }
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
            jsonrefresh.put("StatPass",sharedPrefSys.getString("StatPass","1234"));
            statusReq = jsonrefresh.toString();
        }catch (Exception e)
            {

        }
        try
        {
            JSONObject jsonMotOn = new JSONObject();
            jsonMotOn.put("ReqType","Control");
            jsonMotOn.put("ConPass",sharedPrefSys.getString("ConPass","12345"));
            jsonMotOn.put("OnOff","On");
            MotorOn = jsonMotOn.toString();
        }catch (Exception e)
            {

        }
        try
        {
            JSONObject jsonMotOff = new JSONObject();
            jsonMotOff.put("ReqType","Control");
            jsonMotOff.put("ConPass",sharedPrefSys.getString("ConPass","12345"));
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
                    if(MqttSocket)
                    {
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
                    else {
                        Client myClient = new Client(MotUrl, portnum, statusReq, taskDelegate);
                        myClient.execute();
                    }
                }
            };
            activityTimer.scheduleAtFixedRate(activityTimerTask, 5000, 10000);
        } catch (Exception e) {
         //   Toast.makeText(getApplicationContext(), e.toString(), Toast.LENGTH_LONG);
        }
        Intent SmartKarsh;
        SmartKarsh = new Intent(this,SmartKarshak.class);
        if(!isMyServiceRunning(SmartKarshak.class))
            startService(SmartKarsh);
        txtVStatus.setBackgroundColor(Color.GRAY);
        //Set check Box Status read from previous settings.
        chkBox_AutoEn.setEnabled(false);
        if(sharedPrefUser.getBoolean("AutoEn",false)==true)
            chkBox_AutoEn.setChecked(true);
        else
            chkBox_AutoEn.setChecked(false);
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

                    }
                }

                @Override
                public void onFailure(IMqttToken asyncActionToken, Throwable exception) {
                    Toast.makeText(getApplicationContext(),"Failed to Connect Server",Toast.LENGTH_SHORT).show();
                }
            });
        }catch (Exception e){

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

}
