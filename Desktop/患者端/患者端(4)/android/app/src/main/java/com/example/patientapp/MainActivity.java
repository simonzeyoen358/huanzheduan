package com.example.patientapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import com.example.patientapp.services.ConnectionService;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    private static final String TAG = "MainActivity";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "MainActivity onCreate");

        // 启动连接服务
        startConnectionService();
    }

    private void startConnectionService() {
        Intent serviceIntent = new Intent(this, ConnectionService.class);
        startService(serviceIntent);
        Log.d(TAG, "ConnectionService started");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "MainActivity onDestroy");
    }
}
