package com.SmartKarshak.com.SmartKarshakClient;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.IBinder;
import android.os.PowerManager;
import android.support.annotation.Nullable;
import android.support.v4.app.NotificationCompat;
import android.widget.Toast;

import org.eclipse.paho.client.mqttv3.IMqttActionListener;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.IMqttToken;
import org.eclipse.paho.client.mqttv3.MqttAsyncClient;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.MqttSecurityException;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.json.JSONObject;

import java.util.Timer;
import java.util.TimerTask;

public class SmartKarshak extends Service implements TaskDelegate {

    enum MotorState{
        POWER_FAIL,
        POWER_OK,
        POWER_FAIL_MOTOR_OFF,
        POWER_FAIL_MOTOR_ON,
        POWER_OK_MOTOR_OFF,
        POWER_OK_MOTOR_ON,
        POWER_OK_UPDATING
    }

    enum NetworkState{
        NETWORK_FAIL,
        NETWORK_OK
    }
    int netfailcnt,netokcnt;
    String statusReq;
    String controlReqOn;
    String MotorOn;
    String MotorOff;
    String MotUrl;
    Integer portnum;
    MotorState OldStateMot,CurStateMot;
    NetworkState OldStateNet,CurStateNet;

    PowerManager pwrmngr;
    PowerManager.WakeLock wakeLock;
    SharedPreferences sharedPrefSys, sharedPrefUser;
    TaskDelegate serviceDelegate = this;
    Timer serviceTimer = new Timer();
    Intent mainactivityIntent;
    Uri NotRing;
    NotificationCompat.Builder smrtKarNot;
    long[] VibDur = {500,500,500,500,1000,500,1000,1000};
    boolean AutoStartTrigFlag;
 //   Intent smrtKarNotIntent;
 String MqttServer, MqttServerUrl, MqttUserName, MqttUserPass, MqttClientID,
         MqttSubTopic,MqttPubTopic,DevSerialNum,TCPPortNum;
    Integer MqttQoS = 1;
    Boolean MqttSocket,MqttStatusRecvd;

    MqttAsyncClient SmartKarshakMqttServiceClient;
    String MqttError;
    TimerTask serviceTimerTask = new TimerTask() {
        @Override
        public void run() {

            try {
                wakeLock.acquire();
            }
            catch (Exception e)
            {
                MqttError = e.toString();
            }
            if(MqttSocket)
            {
                if(!MqttStatusRecvd)
                {
                    OnStatusUpdate(null);
                }

                try {
                    MqttMessage message = new MqttMessage(statusReq.getBytes("UTF-8"));
                    message.setQos(MqttQoS);
                    SmartKarshakMqttServiceClient.publish(MqttPubTopic,message);
                    MqttStatusRecvd = false;
                } catch (MqttException e){
                    String msg = e.toString();
                    //        StartMqtt();
                }catch (Exception e)
                {
                    String msg = e.toString();
                }

            }
            else
            {
                Client myClient = new Client(MotUrl, portnum, statusReq, serviceDelegate);
                myClient.execute();
            }
            AutoStartTrigFlag = true;
        }
    };
    private static final String CHANNEL_ID = "SmartKarshakChannel";
    public SmartKarshak() {

    }
    private void StartMotor()
    {
        if(wakeLock!=null) {
            try {
                wakeLock.acquire(5000);
            }catch (Exception e)
            {

            }
        }
        JSONObject jsonControl = new JSONObject();

        portnum = Integer.valueOf(sharedPrefSys.getString("TCPPortNum","8080"));
        try {
            jsonControl.put("ReqType", "Control");
            jsonControl.put("ConPass", sharedPrefSys.getString("ConPass", "12345"));
            jsonControl.put("OnOff", "On");
        }catch (Exception e)
        {

        }
        controlReqOn = jsonControl.toString();
        if(MqttSocket){
            try {
                MqttMessage message = new MqttMessage(controlReqOn.getBytes("UTF-8"));
                message.setQos(MqttQoS);
                SmartKarshakMqttServiceClient.publish(MqttPubTopic,message);
                MqttStatusRecvd = false;
            }catch (Exception e)
            {
                String msg = e.toString();
            }
        }else {
            Client myClient = new Client(MotUrl, portnum, controlReqOn, serviceDelegate);
            myClient.execute();
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        int mStartMode = 1;

        sharedPrefSys = getSharedPreferences("SysConf", Context.MODE_PRIVATE);
        sharedPrefUser = getSharedPreferences("UserConf",Context.MODE_PRIVATE);

        MqttSocket = sharedPrefSys.getBoolean("MqttSocket",true);
        if(MqttSocket)      //Mqtt Method
        {
            DevSerialNum = sharedPrefSys.getString("SerialNo", "");
            MqttServer = sharedPrefSys.getString("Prim_Server", "mqtt.smartkarshak.net");
            TCPPortNum = sharedPrefSys.getString("Sec_PortNo", "1883");
            MqttServerUrl = "tcp://" + MqttServer + ":" + TCPPortNum;
            MqttClientID = DevSerialNum + "_AppSrv";
            MqttSubTopic = DevSerialNum + "_Info";
            MqttPubTopic = DevSerialNum + "_Con";
            MqttUserName = sharedPrefSys.getString("MqttUserName", "SmartKarshak");
            MqttUserPass = sharedPrefSys.getString("MqttUserPass", "12345");
            MqttStatusRecvd = false;
            StartMqtt();
        }
        else {
            MotUrl = sharedPrefSys.getString("Sec_PortNo", "");
            MotUrl += ".";
            MotUrl += sharedPrefSys.getString("Prim_Server", "");
            portnum = Integer.valueOf(sharedPrefSys.getString("TCPPortNum", "8080"));
        }
        try
        {
            JSONObject jsonrefresh = new JSONObject();
            jsonrefresh.put("ReqType","Status");
            jsonrefresh.put("StatPass",sharedPrefSys.getString("StatPass","1234"));
            statusReq = jsonrefresh.toString();
        }catch (Exception e)
        {

        }
        serviceTimer.scheduleAtFixedRate(serviceTimerTask,1000,60000);
        mainactivityIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 1,
               mainactivityIntent, PendingIntent.FLAG_CANCEL_CURRENT);

        Notification notification = new NotificationCompat.Builder(this,CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher_foreground)
                .setContentTitle("Smart Karshak")
                .setContentText("Smart Karshak App")
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(false).build();
     //   notification.flags = NotificationCompat.FLAG_FOREGROUND_SERVICE;
     //   notification.flags = NotificationCompat.FLAG_ONGOING_EVENT;
        startForeground(1234, notification);
        NotRing = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        pwrmngr = (PowerManager) getSystemService(Context.POWER_SERVICE);//.getSystemService(Context.POWER_SERVICE);
        try {
            wakeLock = pwrmngr.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK|PowerManager.ACQUIRE_CAUSES_WAKEUP,"Service WakeLock");
        }catch (Exception e)
        {

        }

        AutoStartTrigFlag = false;
        netfailcnt = netokcnt =0;
        return START_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    public void StartMqtt() {
        try {
         //   MemoryPersistence persistence = new MemoryPersistence();
            SmartKarshakMqttServiceClient = new MqttAsyncClient(MqttServerUrl, MqttClientID, new MemoryPersistence());
        } catch (MqttException e) {
            String test = e.toString();
        }
        MqttConnectOptions mqttOptions = new MqttConnectOptions();
        mqttOptions.setMqttVersion(MqttConnectOptions.MQTT_VERSION_3_1);
        mqttOptions.setUserName(MqttUserName);
        mqttOptions.setPassword(MqttUserPass.toCharArray());
        mqttOptions.setCleanSession(false);
        mqttOptions.setAutomaticReconnect(true);
        // mqttOptions.setKeepAliveInterval(180);
        MqttStatusRecvd = false;

        try {
            final IMqttToken ConnectToken = SmartKarshakMqttServiceClient.connect(mqttOptions);
            ConnectToken.setActionCallback(new IMqttActionListener() {
                @Override
                public void onSuccess(IMqttToken asyncActionToken) {
                    //     Toast.makeText(getApplicationContext(),"Connected to server",Toast.LENGTH_SHORT).show();
                    try {
                        IMqttToken SubToken = SmartKarshakMqttServiceClient.subscribe(MqttSubTopic, 1);
                        SubToken.setActionCallback(new IMqttActionListener() {
                            @Override
                            public void onSuccess(IMqttToken asyncActionToken) {
                                    Toast.makeText(getApplicationContext(),"Subscribed ....",Toast.LENGTH_SHORT).show();
                            }

                            @Override
                            public void onFailure(IMqttToken asyncActionToken, Throwable exception) {
                                String msg = asyncActionToken.toString();
                            }
                        });

                    } catch (Exception e) {
                        String msg = e.toString();
                    }
                }

                @Override
                public void onFailure(IMqttToken asyncActionToken, Throwable exception) {
                      Toast.makeText(getApplicationContext(),"Failed to Connect Server",Toast.LENGTH_SHORT).show();
                }
            });
            try {
                ConnectToken.waitForCompletion();
            } catch (Exception e) {
                String msg = e.toString();
            }
        } catch (MqttSecurityException e) {
            String msg = e.toString();
        } catch (MqttException e) {
            String msg = e.toString();
        } catch (Exception e) {
            String msg = e.toString();
        }
        try {
            IMqttToken SubToken = SmartKarshakMqttServiceClient.subscribe(MqttSubTopic, 1);
            SubToken.setActionCallback(new IMqttActionListener() {
                @Override
                public void onSuccess(IMqttToken asyncActionToken) {
                    Toast.makeText(getApplicationContext(),"Subscribed ....",Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onFailure(IMqttToken asyncActionToken, Throwable exception) {
                    String msg = asyncActionToken.toString();
                }
            });

        } catch (Exception e) {
            String msg = e.toString();
        }
        try {
            SmartKarshakMqttServiceClient.setCallback(new MqttCallbackExtended() {
                @Override
                public void connectComplete(boolean reconnect, String serverURI) {

                }

                @Override
                public void connectionLost(Throwable cause) {
                    CurStateNet = NetworkState.NETWORK_FAIL;
                }

                @Override
                public void messageArrived(String topic, MqttMessage message) throws Exception {
                    MqttStatusRecvd = true;
                    String MqttMsg = message.toString();
                    OnStatusUpdate(MqttMsg);
                }

                @Override
                public void deliveryComplete(IMqttDeliveryToken token) {

                }
            });
        } catch (Exception e) {
            String msg = e.toString();
        }
    }

   @Override
    public void OnStatusUpdate(String StatusString) {

        try {
            JSONObject SysStatus = new JSONObject(StatusString);
            if(SysStatus.get("ReqResp").equals("Status"))
            {
                if((SysStatus.get("PhA").equals("On"))&&(SysStatus.get("PhB").equals("On"))&&(SysStatus.get("PhC").equals("On")))
                {
                    if(SysStatus.get("MotStatus").equals("On"))
                    {
                        CurStateMot = MotorState.POWER_OK_MOTOR_ON;
                    }
                    else if(SysStatus.get("MotStatus").equals("Updating"))
                    {
                        CurStateMot = MotorState.POWER_OK_UPDATING;
                    }
                    else
                    {
                        CurStateMot = MotorState.POWER_OK_MOTOR_OFF;
                    }
                }
                else
                {
                    if(SysStatus.get("MotStatus").equals("On"))
                        CurStateMot = MotorState.POWER_FAIL_MOTOR_ON;
                    else
                        CurStateMot = MotorState.POWER_FAIL_MOTOR_OFF;
                }
                CurStateNet = NetworkState.NETWORK_OK;
            }

        }
        catch (Exception e)
        {
            CurStateNet = NetworkState.NETWORK_FAIL;
        }
        if((OldStateMot != CurStateMot)||(OldStateNet != CurStateNet))
        {
            smrtKarNot = new NotificationCompat.Builder(this,CHANNEL_ID);
            if((CurStateNet != OldStateNet)&&(CurStateNet.equals(NetworkState.NETWORK_FAIL)))
            {
                netfailcnt++;
                netokcnt=0;
                if(netfailcnt >10) {
                    smrtKarNot.setSmallIcon(R.mipmap.ic_launcher_foreground);
                    smrtKarNot.setContentTitle("Network Fail...");
                    smrtKarNot.setContentText("Some Network issue there.. please wait for some time..");
                    OldStateNet = CurStateNet;
                    ShowNotification();
                }
            }
            if((CurStateNet!=OldStateNet)&&(CurStateNet.equals(NetworkState.NETWORK_OK)))
            {
                netokcnt++;
                netfailcnt = 0;
                if(netokcnt>10){
                    smrtKarNot.setSmallIcon(R.mipmap.ic_launcher_foreground);
                    smrtKarNot.setContentTitle("Reconnected Device....");
                    smrtKarNot.setContentText("Network Reconnected device");
                    OldStateNet = CurStateNet;
                    ShowNotification();
                }
            }
            if(OldStateMot != CurStateMot)
            {
                if(CurStateMot == MotorState.POWER_OK_MOTOR_OFF)
                {
                        smrtKarNot.setSmallIcon(R.mipmap.ic_launcher_foreground);
                        smrtKarNot.setContentTitle("Power Ok.. :-)");
                        smrtKarNot.setContentText("Please Tap Here.... " +
                                "To On/Off the Motor");
                }
                else if(CurStateMot == MotorState.POWER_OK_MOTOR_ON) {

                    smrtKarNot.setSmallIcon(R.mipmap.ic_launcher_foreground);
                    smrtKarNot.setContentTitle("Power Ok.. :-)");
                    smrtKarNot.setContentText("Motor is Running..... ");
                }
                else if((CurStateMot == MotorState.POWER_FAIL)||
                        (CurStateMot == MotorState.POWER_FAIL_MOTOR_OFF) ||
                        (CurStateMot == MotorState.POWER_FAIL_MOTOR_ON))
                {
                    smrtKarNot.setSmallIcon(R.mipmap.ic_launcher_foreground);
                    smrtKarNot.setContentTitle("Power Failure..  :-(");
                    smrtKarNot.setContentText("Please Tap Here... " +
                            "to See the Power line status... ");
                }
                OldStateMot = CurStateMot;
                ShowNotification();
            }
        }
        if((CurStateMot == MotorState.POWER_OK_MOTOR_OFF) &&
                (sharedPrefUser.getBoolean("AutoEn",false)==true)&&
                AutoStartTrigFlag == true)
        {
            AutoStartTrigFlag = false;
            StartMotor();
        }

        if(wakeLock!= null) {
            try {
                if(wakeLock.isHeld())
                    wakeLock.release() ;
            }
            catch (Exception e)
            {

            }
        }
    }
    private void ShowNotification()
    {
        Intent smrtKarNotIntent = new Intent(this,MainActivity.class);
        PendingIntent smrtKarNotConIntent = PendingIntent.getActivity(this,0,smrtKarNotIntent,
                PendingIntent.FLAG_CANCEL_CURRENT);
        smrtKarNot.setContentIntent(smrtKarNotConIntent);

        NotificationManager smrtKarNotMgr = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        smrtKarNot.setSound(NotRing);
        smrtKarNot.setVibrate(VibDur);
        try {
            smrtKarNotMgr.notify(0, smrtKarNot.build());
        }catch (Exception e)
        {

        }
    }
}
