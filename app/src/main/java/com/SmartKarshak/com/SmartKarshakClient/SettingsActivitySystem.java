package com.SmartKarshak.com.SmartKarshakClient;

import android.app.ProgressDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.support.v7.app.AppCompatActivity;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import org.json.JSONObject;

public class SettingsActivitySystem extends AppCompatActivity implements TaskDelegate {
    EditText etxtStatPass,etxtConPass,etxtPrimDomain,etxtSecDomain;

    SharedPreferences sharedPref;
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
        etxtPrimDomain          = (EditText)findViewById(R.id.etxtPrimDomain);
        etxtSecDomain           = (EditText)findViewById(R.id.etxtSecDomain);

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
    public boolean btnSave_OnClick(View v)
    {
        SharedPreferences.Editor editor = sharedPref.edit();
        editor.putString("StatPass",etxtStatPass.getText().toString());
        editor.putString("ConPass",etxtConPass.getText().toString());
        editor.putString("SecDomain",etxtSecDomain.getText().toString());
        editor.putString("PrimDomain",etxtPrimDomain.getText().toString());
        editor.commit();
        Toast.makeText(getApplicationContext(),"Settings successfully Saved",Toast.LENGTH_LONG).show();
        finish();
        return true;
    }

    private void UpdateScreen()
    {
        sharedPref = getSharedPreferences("SysConf",Context.MODE_PRIVATE);
        //Read Saved values of the Objects
        etxtStatPass.setText(sharedPref.getString("StatPass","1234"));
        etxtConPass.setText(sharedPref.getString("ConPass","12345"));
        etxtPrimDomain.setText(sharedPref.getString("PrimDomain","smartkarshak.com"));
        etxtSecDomain.setText(sharedPref.getString("SecDomain",""));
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
