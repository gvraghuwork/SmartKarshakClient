package com.SmartKarshak.com.SmartKarshakClient;

import android.app.ProgressDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.support.v7.app.AppCompatActivity;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

public class SettingsActivitySystem extends AppCompatActivity implements TaskDelegate {
    EditText etxtStatPass,etxtConPass,etxtPrim_Server,etxtSec_PortNo,etxtSerialNo,etxtUserName,etxtUserPass;
    TextView txtVStatPass,txtVConPass,txtVPrim_Server,txtVSec_PortNo,txtVSerialNo,txtVUserName,txtVUserPass;
    RadioButton radMqtt,radSocket;
    SharedPreferences sharedPref;
    Boolean MqttSocket;
   // String UpdateUrl  = "192.168.1.1";
    String ddnsuser;
    public ProgressDialog dialog = null;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings_system);


        //get handles for all EditText Objects
        etxtStatPass            = (EditText)findViewById(R.id.etxtStatPass);
        etxtConPass             = (EditText)findViewById(R.id.etxtConPass);
        etxtPrim_Server         = (EditText)findViewById(R.id.etxtPrim_Server);
        etxtSec_PortNo          = (EditText)findViewById(R.id.etxtSec_PortNum);
        etxtSerialNo            = (EditText)findViewById(R.id.etxtSerialNo);
        etxtUserName            = (EditText)findViewById(R.id.etxtUserName);
        etxtUserPass            = (EditText)findViewById(R.id.etxtUserPass);

        txtVStatPass            = (TextView)findViewById(R.id.txtVStatPass);
        txtVConPass             = (TextView)findViewById(R.id.txtVConPass);
        txtVPrim_Server         = (TextView)findViewById(R.id.txtVPrim_Server);
        txtVSec_PortNo          = (TextView)findViewById(R.id.txtVSec_PortNum);
        txtVSerialNo            = (TextView)findViewById(R.id.txtVSerialNo);
        txtVUserName            = (TextView)findViewById(R.id.txtVUserName);
        txtVUserPass            = (TextView)findViewById(R.id.txtVUserPass);

        radMqtt                 = (RadioButton)findViewById(R.id.radMqtt);
        radSocket               = (RadioButton)findViewById(R.id.radSocket);

        sharedPref = getSharedPreferences("SysConf",Context.MODE_PRIVATE);
        MqttSocket = sharedPref.getBoolean("MqttSocket",true);

        UpdateScreen();
        dialog = new ProgressDialog(this);
        dialog.setProgressStyle(ProgressDialog.STYLE_SPINNER);
        dialog.setMessage("Please Wait while connecting....");
        dialog.setIndeterminate(true);
        dialog.setCanceledOnTouchOutside(false);

        this.setTitle("System Settings");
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
        SharedPreferences.Editor editor = sharedPref.edit();
        if(MqttSocket){
            editor.putString("Prim_Server",etxtPrim_Server.getText().toString());
            editor.putString("Sec_PortNo",etxtSec_PortNo.getText().toString());
            editor.putString("SerialNo",etxtSerialNo.getText().toString());
            editor.putString("MqttUserName",etxtUserName.getText().toString());
            editor.putString("MqttUserPass",etxtUserPass.getText().toString());
        }
        else {
            editor.putString("Sec_PortNo", etxtSec_PortNo.getText().toString());
            editor.putString("Prim_Server", etxtPrim_Server.getText().toString());
        }
        editor.putString("StatPass", etxtStatPass.getText().toString());
        editor.putString("ConPass", etxtConPass.getText().toString());
        editor.putBoolean("MqttSocket",MqttSocket);
        editor.commit();
        Toast.makeText(getApplicationContext(),"Settings successfully Saved",Toast.LENGTH_LONG).show();
        finish();
      //  return true;
    }
    public void radMqtt_OnClick(View v)
    {
        MqttSocket = true;
        UpdateScreen();
    }
    public void radSocket_OnClick(View v)
    {
        MqttSocket = false;
        UpdateScreen();
    }
    private void UpdateScreen()
    {
        //Read Saved values of the Objects
        if(MqttSocket) {
            radMqtt.setChecked(true);
            radSocket.setChecked(false);

            //Make visible of invisible objects
            txtVSerialNo.setVisibility(View.VISIBLE);
            txtVUserName.setVisibility(View.VISIBLE);
            txtVUserPass.setVisibility(View.VISIBLE);
            etxtSerialNo.setVisibility(View.VISIBLE);
            etxtUserName.setVisibility(View.VISIBLE);
            etxtUserPass.setVisibility(View.VISIBLE);

            //Make Relevant Text
            txtVPrim_Server.setText("Server Address");
            txtVSec_PortNo.setText("Port Number");
            txtVSerialNo.setText("Serial Number");
            txtVUserName.setText("User Name");
            txtVUserPass.setText("User Password");

            etxtConPass.setText(sharedPref.getString("ConPass","12345"));
            etxtStatPass.setText(sharedPref.getString("StatPass","1234"));
            etxtPrim_Server.setText(sharedPref.getString("Prim_Server","mqtt.smartkarshak.net"));
            etxtSec_PortNo.setText(sharedPref.getString("Sec_PortNo","1883"));
            etxtSerialNo.setText(sharedPref.getString("SerialNo","SMKR00000"));
            etxtUserName.setText(sharedPref.getString("MqttUserName","SmartKarshak"));
            etxtUserPass.setText(sharedPref.getString("MqttUserPass","12345"));

        }
        else {
            radMqtt.setChecked(false);
            radSocket.setChecked(true);
            //Make visible of invisible objects
            txtVSerialNo.setVisibility(View.INVISIBLE);
            txtVUserName.setVisibility(View.INVISIBLE);
            txtVUserPass.setVisibility(View.INVISIBLE);
            etxtSerialNo.setVisibility(View.INVISIBLE);
            etxtUserName.setVisibility(View.INVISIBLE);
            etxtUserPass.setVisibility(View.INVISIBLE);

            //Make Relevant Text
            txtVPrim_Server.setText("Primary Domain");
            txtVSec_PortNo.setText("Secondary Domain");
            etxtStatPass.setText(sharedPref.getString("StatPass", "1234"));
            etxtConPass.setText(sharedPref.getString("ConPass", "12345"));
            etxtPrim_Server.setText(sharedPref.getString("Prim_Server", "smartkarshak.net"));
            etxtSec_PortNo.setText(sharedPref.getString("Sec_PortNo", ""));
        }
    }

    @Override
    public void OnStatusUpdate(String result) {
        dialog.cancel();
        try{
            JSONObject UpdateStatus = new JSONObject(result);
            if(UpdateStatus.get("ReqResp")=="Update")
                Toast.makeText(getApplicationContext(),"Successfully Updated",Toast.LENGTH_LONG).show();
            else
                Toast.makeText(getApplicationContext(),"Failed to Update",Toast.LENGTH_LONG).show();
        }
        catch (Exception e)
        {
            Toast.makeText(getApplicationContext(),"Failed to Update....",Toast.LENGTH_LONG).show();
        }
    }
}
