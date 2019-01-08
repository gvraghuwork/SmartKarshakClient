package com.SmartKarshak.com.SmartKarshakClient;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.os.PowerManager;
import android.support.annotation.Nullable;


import android.support.v4.app.NotificationCompat;
import android.support.v4.app.NotificationManagerCompat;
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
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Timer;
import java.util.TimerTask;

public class SmartKarshak extends Service {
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
    int ArrayLength = 5;
    int netfailcnt[],netokcnt[];
    String[] statusReq;// = new String[ArrayLength];
    String[] controlReqOn;// = new String[ArrayLength];

    Integer portnum;
    MotorState[] OldStateMot;// = new MotorState[ArrayLength];
    MotorState[] CurStateMot;// = new MotorState[ArrayLength];
    NetworkState[] OldStateNet;// = new NetworkState[ArrayLength];
    NetworkState[] CurStateNet;// = new NetworkState[ArrayLength];

    PowerManager pwrmngr;
    PowerManager.WakeLock wakeLock;
    SharedPreferences MotorsConfig;
    SharedPreferences[] sharedPrefUser;// = new SharedPreferences[ArrayLength];
    Timer serviceTimer = new Timer();
    Intent mainactivityIntent;
    Uri NotRing;
    NotificationCompat.Builder smrtKarNot;
    long[] VibDur = {500,500,500,500,1000,500,1000,1000};
    boolean[] AutoStartTrigFlag;// = new boolean[ArrayLength];
    String[] MqttServer;// = new String[ArrayLength];
    String[] MqttUserName;// = new String[ArrayLength];
    String[] MqttUserPass;// = new String[ArrayLength];
    String[] MqttClientID;// = new String[ArrayLength];
    String[] MqttSubTopic;// = new String[ArrayLength];
    String[] MqttPubTopic;// = new String[ArrayLength];
    String[] DevSerialNum;// = new String[ArrayLength];
    String[] TCPPortNum;// = new String[ArrayLength];
    String[] StatPass;// = new String[ArrayLength];
    String[] ConPass;// = new String[ArrayLength];
    String[] SysNewPass;// = new String[ArrayLength];
    String[] MotorName;// = new String[ArrayLength];
    Integer[] MqttQoS;// = new Integer[ArrayLength];
    Boolean[] MqttStatusRecvd;//  = new Boolean[ArrayLength];
    MqttAsyncClient[] SmartKarshakMqttServiceClient;// = new MqttAsyncClient[ArrayLength];
    String[] MqttError;// = new String[ArrayLength];
    Integer NumOfMotors = 0;
    JSONArray SysConfArray = new JSONArray();
    int TimerDur = 60000;
    TimerTask serviceTimerTask = new TimerTask() {
        @Override
        public void run() {
            try {
                wakeLock.acquire();
                for (int cnt = 0; cnt < NumOfMotors; cnt++) {

                    if (!MqttStatusRecvd[cnt]) {
                        try {
                            OnStatusUpdate(null, cnt);
                        }catch (Exception e)
                        {

                        }
                    }
                    try {
                        MqttMessage message = new MqttMessage(statusReq[cnt].getBytes("UTF-8"));
                        message.setQos(MqttQoS[cnt]);
                        SmartKarshakMqttServiceClient[cnt].publish(MqttPubTopic[cnt], message);
                        MqttStatusRecvd[cnt] = false;
                    } catch (MqttException e) {
                        String msg = e.toString();
                        //        StartMqtt();
                    } catch (Exception e) {
                        String msg = e.toString();
                    }
                    AutoStartTrigFlag[cnt] = true;
                }
            } catch (Exception e) {
             //   MqttError = e.toString();
            }

        }
    };
    private static final String CHANNEL_ID = "Smart Karshak Channel";
    public SmartKarshak() {

      //  statusReq = new String[];
    }
    private void StartMotor(int MotNum)
    {
        //int MotNum;
        if(wakeLock!=null) {
            try {
                wakeLock.acquire(5000);
            }catch (Exception e)
            {

            }
        }
        JSONObject jsonControl = new JSONObject();

        portnum = Integer.valueOf(TCPPortNum[MotNum]);
        try {
            jsonControl.put("ReqType", "Control");
            jsonControl.put("ConPass", ConPass[MotNum]);
            jsonControl.put("OnOff", "On");
        }catch (Exception e)
        {

        }
        controlReqOn[MotNum] = jsonControl.toString();
        try {
            MqttMessage message = new MqttMessage(controlReqOn[MotNum].getBytes("UTF-8"));
            message.setQos(MqttQoS[MotNum]);
            SmartKarshakMqttServiceClient[MotNum].publish(MqttPubTopic[MotNum],message);
            MqttStatusRecvd[MotNum] = false;
        }catch (Exception e)
        {
            String msg = e.toString();
        }

    }
    private void AllocMemToArrays()
    {
        statusReq = new String[NumOfMotors];
        controlReqOn = new String[NumOfMotors];

        OldStateMot = new MotorState[NumOfMotors];
        CurStateMot = new MotorState[NumOfMotors];
        OldStateNet = new NetworkState[NumOfMotors];
        CurStateNet = new NetworkState[NumOfMotors];
        sharedPrefUser = new SharedPreferences[NumOfMotors];
        MqttServer = new String[NumOfMotors];
        MqttUserName = new String[NumOfMotors];
        MqttUserPass = new String[NumOfMotors];
        MqttClientID = new String[NumOfMotors];
        MqttSubTopic = new String[NumOfMotors];
        MqttPubTopic = new String[NumOfMotors];
        DevSerialNum = new String[NumOfMotors];
        TCPPortNum = new String[NumOfMotors];
        StatPass = new String[NumOfMotors];
        ConPass = new String[NumOfMotors];
        SysNewPass = new String[NumOfMotors];
        MotorName = new String[NumOfMotors];
        MqttQoS = new Integer[NumOfMotors];
        MqttStatusRecvd  = new Boolean[NumOfMotors];
        SmartKarshakMqttServiceClient = new MqttAsyncClient[NumOfMotors];
        MqttError = new String[NumOfMotors];
        netfailcnt = new int[NumOfMotors];
        netokcnt = new int[NumOfMotors];
        MqttError = new String[NumOfMotors];
        AutoStartTrigFlag = new boolean[NumOfMotors];
    }
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        int mStartMode = 1;

        MotorsConfig = getSharedPreferences(getString(R.string.SysConf),Context.MODE_PRIVATE);
      //  sharedPrefUser = getSharedPreferences("UserConf",Context.MODE_PRIVATE);
        try {  //Start of  If Motors present atleast 1
            SysConfArray = new JSONArray(MotorsConfig.getString(getString(R.string.MotorsInfo),""));
            NumOfMotors = SysConfArray.length();
            if(NumOfMotors > 0 )
                 AllocMemToArrays();
            for(int cnt=0;cnt<NumOfMotors;cnt++) {
                JSONObject MotorConfig = new JSONObject(SysConfArray.getString(cnt));
                DevSerialNum[cnt] = MotorConfig.getString("SerialNum");
                TCPPortNum[cnt] = MotorConfig.getString("TCPPortNum");
                MqttServer[cnt] = "tcp://"+MotorConfig.getString("MqttServer")+ ":"+TCPPortNum[cnt];

            //    MqttServerUrl = "tcp://" + MqttServer + ":" + TCPPortNum;
                MqttClientID[cnt] = DevSerialNum[cnt] + "_AppSrv";
                MqttSubTopic[cnt] = DevSerialNum[cnt] + "_Info";
                MqttPubTopic[cnt] = DevSerialNum[cnt] + "_Con";
                MqttUserName[cnt] = MotorConfig.getString("MqttUserName");
                MqttUserPass[cnt] = MotorConfig.getString("MqttUserPass");
                MqttStatusRecvd[cnt] = false;
                MotorName[cnt] = MotorConfig.getString("MotorName");
                ConPass[cnt] = MotorConfig.getString("ConPass");
                StatPass[cnt] = MotorConfig.getString("StatPass");
                SysNewPass[cnt] = MotorConfig.getString("SysNewPass");
                sharedPrefUser[cnt] = getSharedPreferences(MotorName[cnt],Context.MODE_PRIVATE);
                try
                {
                    JSONObject jsonrefresh = new JSONObject();
                    jsonrefresh.put("ReqType","Status");
                    jsonrefresh.put("StatPass",StatPass[cnt]);
                    statusReq[cnt] = jsonrefresh.toString();
                }catch (Exception e)
                {
                    Toast.makeText(getApplicationContext(),String.format("Some error in %s Configuration",MotorName[cnt]),Toast.LENGTH_LONG).show();
                }
                AutoStartTrigFlag[cnt] = false;
                netfailcnt[cnt] = netokcnt[cnt] =0;
            }
        }catch (Exception e)
        {

        }  //End of If Motors present atleast 1


        StartMqtt();

        serviceTimer.scheduleAtFixedRate(serviceTimerTask,10000,TimerDur);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            String channelName = "Smart Karshak Service";
            NotificationChannel chan = new NotificationChannel(CHANNEL_ID, channelName, NotificationManager.IMPORTANCE_DEFAULT);
            chan.setLightColor(Color.GREEN);
            chan.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);

            NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            assert manager != null;
            manager.createNotificationChannel(chan);
        }
        mainactivityIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 1,
                mainactivityIntent, PendingIntent.FLAG_CANCEL_CURRENT);
        Notification notification = new NotificationCompat.Builder(this,CHANNEL_ID)
                .setOngoing(true)
                .setSmallIcon(R.mipmap.ic_launcher_foreground)
                .setContentTitle("Smart Karshak")
                .setContentText("Smart Karshak App")
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(false).build();

        startForeground(1234, notification);

        //   notification.flags = NotificationCompat.FLAG_FOREGROUND_SERVICE;
        //   notification.flags = NotificationCompat.FLAG_ONGOING_EVENT;

        NotRing = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        pwrmngr = (PowerManager) getSystemService(Context.POWER_SERVICE);//.getSystemService(Context.POWER_SERVICE);
        try {
            wakeLock = pwrmngr.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK|PowerManager.ACQUIRE_CAUSES_WAKEUP,"SmartKarshak:wakelock");
        }catch (Exception e)
        {

        }
        return START_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
    public void StartMqtt() {
        for (int cnt = 0; cnt < NumOfMotors; cnt++) {
            try {
                //   MemoryPersistence persistence = new MemoryPersistence();

                SmartKarshakMqttServiceClient[cnt] = new MqttAsyncClient(MqttServer[cnt], MqttClientID[cnt], new MemoryPersistence());
            } catch (MqttException e) {
                Toast.makeText(getApplicationContext(), String.format("Failed to Start Service for %s", MotorName[cnt]), Toast.LENGTH_LONG).show();
            }
            MqttConnectOptions mqttOptions = new MqttConnectOptions();
            mqttOptions.setMqttVersion(MqttConnectOptions.MQTT_VERSION_3_1);
            mqttOptions.setUserName(MqttUserName[cnt]);
            mqttOptions.setPassword(MqttUserPass[cnt].toCharArray());
            mqttOptions.setCleanSession(false);
            mqttOptions.setAutomaticReconnect(true);
            // mqttOptions.setKeepAliveInterval(180);
            MqttStatusRecvd[cnt] = false;
            MqttQoS[cnt] = 1;

            try {
                final IMqttToken ConnectToken = SmartKarshakMqttServiceClient[cnt].connect(mqttOptions);
                final int DevCnt = cnt;
                final int DevQos = MqttQoS[cnt];
                ConnectToken.setActionCallback(new IMqttActionListener() {
                    @Override
                    public void onSuccess(IMqttToken asyncActionToken) {
                        //     Toast.makeText(getApplicationContext(),"Connected to server",Toast.LENGTH_SHORT).show();
                        try {
                            IMqttToken SubToken = SmartKarshakMqttServiceClient[DevCnt].subscribe(MqttSubTopic[DevCnt], DevQos);
                            SubToken.setActionCallback(new IMqttActionListener() {
                                @Override
                                public void onSuccess(IMqttToken asyncActionToken) {
                                    Toast.makeText(getApplicationContext(), String.format("%s Subscribed...", MotorName[DevCnt]), Toast.LENGTH_SHORT).show();
                                }

                                @Override
                                public void onFailure(IMqttToken asyncActionToken, Throwable exception) {
                                    Toast.makeText(getApplicationContext(), String.format("%s Failed Subscribe....", MotorName[DevCnt]), Toast.LENGTH_LONG).show();
                                }
                            });

                        } catch (Exception e) {
                            String msg = e.toString();
                        }
                    }

                    @Override
                    public void onFailure(IMqttToken asyncActionToken, Throwable exception) {
                        Toast.makeText(getApplicationContext(), "Failed to Connect Server", Toast.LENGTH_SHORT).show();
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
                IMqttToken SubToken = SmartKarshakMqttServiceClient[cnt].subscribe(MqttSubTopic[cnt], MqttQoS[cnt]);
                final int DevCnt = cnt;
                SubToken.setActionCallback(new IMqttActionListener() {
                    @Override
                    public void onSuccess(IMqttToken asyncActionToken) {
                        Toast.makeText(getApplicationContext(), String.format("%s Subscribed...", MotorName[DevCnt]), Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onFailure(IMqttToken asyncActionToken, Throwable exception) {
                        Toast.makeText(getApplicationContext(), String.format("%s Failed Subscribe....", MotorName[DevCnt]), Toast.LENGTH_LONG).show();
                    }
                });
            } catch (Exception e) {
                String msg = e.toString();
            }
            try {
                final int DevCnt = cnt;
                SmartKarshakMqttServiceClient[cnt].setCallback(new MqttCallbackExtended() {

                    @Override
                    public void connectComplete(boolean reconnect, String serverURI) {

                    }

                    @Override
                    public void connectionLost(Throwable cause) {

                        CurStateNet[DevCnt] = SmartKarshak.NetworkState.NETWORK_FAIL;
                    }

                    @Override
                    public void messageArrived(String topic, MqttMessage message) throws Exception {
                        MqttStatusRecvd[DevCnt] = true;
                        String MqttMsg = message.toString();
                        OnStatusUpdate(MqttMsg,DevCnt);
                    }

                    @Override
                    public void deliveryComplete(IMqttDeliveryToken token) {

                    }
                });
            } catch (Exception e) {
                String msg = e.toString();
            }
        }
    }
    public void OnStatusUpdate(String StatusString,int MotorNum) {

        try {
            JSONObject SysStatus = new JSONObject(StatusString);
            if(SysStatus.get("ReqResp").equals("Status"))
            {
                if((SysStatus.get("PhA").equals("On"))&&(SysStatus.get("PhB").equals("On"))&&(SysStatus.get("PhC").equals("On")))
                {
                    if(SysStatus.get("MotStatus").equals("On"))
                    {
                        CurStateMot[MotorNum] = SmartKarshak.MotorState.POWER_OK_MOTOR_ON;
                    }
                    else if(SysStatus.get("MotStatus").equals("Updating"))
                    {
                        CurStateMot[MotorNum] = SmartKarshak.MotorState.POWER_OK_UPDATING;
                    }
                    else
                    {
                        CurStateMot[MotorNum] = SmartKarshak.MotorState.POWER_OK_MOTOR_OFF;
                    }
                }
                else
                {
                    if(SysStatus.get("MotStatus").equals("On"))
                        CurStateMot[MotorNum] = SmartKarshak.MotorState.POWER_FAIL_MOTOR_ON;
                    else
                        CurStateMot[MotorNum] = SmartKarshak.MotorState.POWER_FAIL_MOTOR_OFF;
                }
                CurStateNet[MotorNum] = SmartKarshak.NetworkState.NETWORK_OK;
            }

        }
        catch (Exception e)
        {
            CurStateNet[MotorNum] = SmartKarshak.NetworkState.NETWORK_FAIL;
        }
        if((OldStateMot[MotorNum] != CurStateMot[MotorNum])||(OldStateNet[MotorNum] != CurStateNet[MotorNum]))
        {

            smrtKarNot = new NotificationCompat.Builder(this,CHANNEL_ID);
            smrtKarNot.setContentTitle(MotorName[MotorNum]);
            if((CurStateNet[MotorNum] != OldStateNet[MotorNum])&&(CurStateNet[MotorNum].equals(SmartKarshak.NetworkState.NETWORK_FAIL)))
            {
                netfailcnt[MotorNum]++;
                netokcnt[MotorNum]=0;
                if(netfailcnt[MotorNum] >10) {
                    smrtKarNot.setSmallIcon(R.mipmap.ic_launcher_foreground);
                    smrtKarNot.setContentText(String.format("Some Network Issue for %s.... Please wait for some time....",MotorName[MotorNum]));
                    OldStateNet = CurStateNet;
                    ShowNotification(MotorNum);
                }
            }
            if((CurStateNet[MotorNum]!=OldStateNet[MotorNum])&&(CurStateNet[MotorNum].equals(SmartKarshak.NetworkState.NETWORK_OK)))
            {
                netokcnt[MotorNum]++;
                netfailcnt[MotorNum] = 0;
                if(netokcnt[MotorNum]>10){
                    smrtKarNot.setSmallIcon(R.mipmap.ic_launcher_foreground);
                    smrtKarNot.setContentText(String.format("%s Network Reconnected....",MotorName[MotorNum]));
                    OldStateNet = CurStateNet;
                    ShowNotification(MotorNum);
                }
            }
            if(OldStateMot[MotorNum] != CurStateMot[MotorNum])
            {
                if(CurStateMot[MotorNum] == SmartKarshak.MotorState.POWER_OK_MOTOR_OFF)
                {
                    smrtKarNot.setSmallIcon(R.mipmap.ic_launcher_foreground);
                    smrtKarNot.setContentText(String.format("Power Ok for %s,  Tap Here.... To On/Off %s",MotorName[MotorNum],MotorName[MotorNum]));
                }
                else if(CurStateMot[MotorNum] == SmartKarshak.MotorState.POWER_OK_MOTOR_ON) {

                    smrtKarNot.setSmallIcon(R.mipmap.ic_launcher_foreground);
                    smrtKarNot.setContentText(String.format("Power Ok :-) ..., %s is Running....",MotorName[MotorNum]));
                }
                else if((CurStateMot[MotorNum] == SmartKarshak.MotorState.POWER_FAIL)||
                        (CurStateMot[MotorNum] == SmartKarshak.MotorState.POWER_FAIL_MOTOR_OFF) ||
                        (CurStateMot[MotorNum] == SmartKarshak.MotorState.POWER_FAIL_MOTOR_ON))
                {
                    smrtKarNot.setSmallIcon(R.mipmap.ic_launcher_foreground);
                    smrtKarNot.setContentText(String.format("Power Failure... :-( for %s...  Tap Here.... to see the Power Line Status",MotorName[MotorNum]));
                }
                OldStateMot[MotorNum] = CurStateMot[MotorNum];
                ShowNotification(MotorNum);
            }
        }
    //    Boolean sample = sharedPrefUser[MotorNum].getBoolean("AutoEn",false);
        if((CurStateMot[MotorNum] == SmartKarshak.MotorState.POWER_OK_MOTOR_OFF) &&
                (sharedPrefUser[MotorNum].getBoolean("AutoEn",false)==true)&&
                AutoStartTrigFlag[MotorNum] == true)
        {
            AutoStartTrigFlag[MotorNum] = false;
            StartMotor(MotorNum);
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
    private void ShowNotification(int MotorNum)
    {
        Intent smrtKarNotIntent = new Intent(this,MotorClass.class);

        try {
            String M_SysConf = SysConfArray.getString(MotorNum).toString();
            Bundle extras = new Bundle();
            extras.putString("M_SysConf", M_SysConf);
            smrtKarNotIntent.putExtras(extras);
         //   startActivity(smrtKarNotIntent);
            smrtKarNotIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        }catch (Exception e)
        {

        }

        PendingIntent smrtKarNotConIntent = PendingIntent.getActivity(this,0,smrtKarNotIntent,
                PendingIntent.FLAG_CANCEL_CURRENT);
        smrtKarNot.setContentIntent(smrtKarNotConIntent);

    //    NotificationManager smrtKarNotMgr = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationManagerCompat smrtKarNotMgr = NotificationManagerCompat.from(this);
        smrtKarNot.setSound(NotRing);
        smrtKarNot.setVibrate(VibDur);
        try {
            smrtKarNotMgr.notify(0, smrtKarNot.build());
        }catch (Exception e)
        {
            String msg = e.toString();
        }
    }
}
