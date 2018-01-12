package com.SmartKarshak.com.SmartKarshakClient;

import android.app.Notification;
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
import android.support.v4.app.NotificationCompat;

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
    TimerTask serviceTimerTask = new TimerTask() {
        @Override
        public void run() {
            if(wakeLock!=null) {
               try {
                   wakeLock.acquire(5000);
               }catch (Exception e)
               {

               }
            }
            JSONObject jsonrefresh = new JSONObject();
            MotUrl = sharedPrefSys.getString("SecDomain","");
            MotUrl += ".";
            MotUrl += sharedPrefSys.getString("PrimDomain","");
            portnum = Integer.valueOf(sharedPrefSys.getString("TCPPortNum","8080"));
            try
            {
                jsonrefresh.put("ReqType","Status");
                jsonrefresh.put("StatPass",sharedPrefSys.getString("StatPass","1234"));

            }catch (Exception e)
            {

            }
            statusReq = jsonrefresh.toString();
            Client myClient = new Client(MotUrl,portnum,statusReq,serviceDelegate);
            myClient.execute();
            AutoStartTrigFlag = true;
        }
    };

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
        MotUrl = sharedPrefSys.getString("SecDomain","");
        MotUrl += ".";
        MotUrl += sharedPrefSys.getString("PrimDomain","");
        portnum = Integer.valueOf(sharedPrefSys.getString("TCPPortNum","8080"));
        try {
            jsonControl.put("ReqType", "Control");
            jsonControl.put("ConPass", sharedPrefSys.getString("ConPass", "12345"));
            jsonControl.put("OnOff", "On");
        }catch (Exception e)
        {

        }
        controlReqOn = jsonControl.toString();
        Client myClient = new Client(MotUrl,portnum,controlReqOn,serviceDelegate);
        myClient.execute();
    }
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        int mStartMode = 1;

        sharedPrefSys = getSharedPreferences("SysConf", Context.MODE_PRIVATE);
        sharedPrefUser = getSharedPreferences("UserConf",Context.MODE_PRIVATE);

        serviceTimer.scheduleAtFixedRate(serviceTimerTask,1000,60000);
        mainactivityIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 1,
               mainactivityIntent, PendingIntent.FLAG_CANCEL_CURRENT);
        Notification notification = new NotificationCompat.Builder(this)
                .setSmallIcon(R.mipmap.ic_launcher_foreground)
                .setContentTitle("Smart Karshak")
                .setContentText("Smart Karshak App")
                .setContentIntent(pendingIntent).build();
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
    @Override
    public IBinder onBind(Intent intent) {
        // TODO: Return the communication channel to the service.
        throw new UnsupportedOperationException("Not yet implemented");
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
            smrtKarNot = new NotificationCompat.Builder(this);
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
