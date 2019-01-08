package com.SmartKarshak.com.SmartKarshakClient;

import android.app.ActivityManager;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.support.v7.app.AppCompatActivity;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

import org.json.JSONArray;
import org.json.JSONObject;

public class SettingsActivitySystem extends AppCompatActivity {
    EditText eTxt_MotorName;
    TextView txtV_SerialNo;
    Button btnBack,btnSave,btnScan;
    SharedPreferences sharedPref;
    Boolean MqttSocket;
   // String UpdateUrl  = "192.168.1.1";
    String ddnsuser;
    public ProgressDialog dialog = null;
    private IntentIntegrator qrScan;
    JSONObject NewMotorInfo;
    String MotorInfoStrNew;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings_system);

        txtV_SerialNo = findViewById(R.id.txtV_SerialNum);
        eTxt_MotorName = findViewById(R.id.eTxt_MotorName);
        btnBack = findViewById(R.id.btn_back);
        btnSave = findViewById(R.id.btn_Save);
        btnScan = findViewById(R.id.btn_Scan);

        sharedPref = getSharedPreferences(getString(R.string.SysConf),Context.MODE_PRIVATE);
    //    MqttSocket = sharedPref.getBoolean("MqttSocket",true);

        UpdateScreen();
        /*
        dialog = new ProgressDialog(this);
        dialog.setProgressStyle(ProgressDialog.STYLE_SPINNER);
        dialog.setMessage("Please Wait while connecting....");
        dialog.setIndeterminate(true);
        dialog.setCanceledOnTouchOutside(false);
        */
        this.setTitle("Register New Smart Karshak Device");
        try {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setLogo(R.mipmap.ic_launcher_foreground);
            getSupportActionBar().setDisplayUseLogoEnabled(true);
        }catch (Exception e)
            {

            }
        }

    public boolean onOptionsItemSelected(MenuItem item)
    {
        finish();
        return true;
    }
    public void btnSave_OnClick(View v)
    {
        if(eTxt_MotorName.getText().toString().isEmpty()==false)
        {
            sharedPref = getSharedPreferences(getString(R.string.SysConf),Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = sharedPref.edit();
            try {
                JSONArray MotorsInfo = new JSONArray(sharedPref.getString(getString(R.string.MotorsInfo), "[]"));
                boolean MotorReg = false;
                boolean NameReg  = false;
                for(int cnt = 0;cnt < MotorsInfo.length();cnt++)
                {
                    JSONObject MotorInfoTemp = MotorsInfo.getJSONObject(cnt);
                    if(MotorInfoTemp.getString("SerialNum").equals(NewMotorInfo.getString("SerialNum"))){
                        MotorReg = true;
                        break;
                    }
                    if(MotorInfoTemp.getString("MotorName").equals(eTxt_MotorName.getText().toString()))
                    {
                        NameReg = true;
                        break;
                    }
                }
                if(MotorReg || NameReg) {
                    if(MotorReg) {
                        Toast.makeText(getApplicationContext(), "The Device is already Registered", Toast.LENGTH_LONG).show();
                        btnSave.setEnabled(false);
                    }
                    if(NameReg)
                    {
                        Toast.makeText(getApplicationContext(),"Name is already Saved",Toast.LENGTH_LONG).show();
                    }
                }
                else
                {
                    NewMotorInfo.put("MotorName", eTxt_MotorName.getText());
                    MotorsInfo.put(NewMotorInfo);
                    editor.putString(getString(R.string.MotorsInfo), MotorsInfo.toString());
                    editor.apply();
                    Toast.makeText(getApplicationContext(), "Settings successfully Saved", Toast.LENGTH_LONG).show();
                    RestartService();
                    //if new device is registered automatically open the Device Page
                    Intent startactivityMotor = new Intent(SettingsActivitySystem.this,MotorClass.class);
                    Bundle extras = new Bundle();
                    extras.putString("M_SysConf",NewMotorInfo.toString());
                    startactivityMotor.putExtras(extras);
                    startActivity(startactivityMotor);
                    startactivityMotor.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                }

             //   btnSave.setEnabled(false);
            }
            catch (Exception e)
            {
                JSONArray MotorsInfo = new JSONArray();
                MotorsInfo.put(NewMotorInfo);
                editor.putString(getString(R.string.SysConf),MotorsInfo.toString());
                editor.commit();
                Toast.makeText(getApplicationContext(), "Settings successfully Saved", Toast.LENGTH_LONG).show();
                RestartService();
                //if new device is registered automatically open the Device Page
                Intent startactivityMotor = new Intent(SettingsActivitySystem.this,MotorClass.class);
                Bundle extras = new Bundle();
                extras.putString("M_SysConf",NewMotorInfo.toString());
                startactivityMotor.putExtras(extras);
                startActivity(startactivityMotor);
                startactivityMotor.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            }
        }
        else
        {
            Toast.makeText(getApplicationContext(),"Please Enter Valid Name for your Pump Set",Toast.LENGTH_LONG).show();
        }

        //finish();
      //  return true;

    }

    public void btnScan_OnClick(View v)
    {
        qrScan = new IntentIntegrator(this);
        qrScan.initiateScan();
    }
    public void btnBack_OnClick(View v)
    {
        Intent startMainactivity = new Intent( SettingsActivitySystem.this,MainActivity.class);
        startActivity(startMainactivity);
    }
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK) {
                String MotorInfoStrNew = data.getStringExtra("SCAN_RESULT");
                try {
                    NewMotorInfo = new JSONObject(MotorInfoStrNew);
                    txtV_SerialNo.setText(NewMotorInfo.getString("SerialNum"));
                    btnSave.setEnabled(true);
                }catch (Exception e)
                {
                    Toast.makeText(getApplicationContext(),"Failed to Read the QR Code",Toast.LENGTH_LONG).show();
                }

            }
            if(resultCode == RESULT_CANCELED){
                //handle cancel
            }
        super.onActivityResult(requestCode, resultCode, data);
    }
    private void UpdateScreen()
    {
        //Read Saved values of the Objects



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
