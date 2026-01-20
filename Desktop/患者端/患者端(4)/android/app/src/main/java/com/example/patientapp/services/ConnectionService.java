package com.example.patientapp.services;

import android.app.Service;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.os.IBinder;
import android.util.Log;

import com.example.patientapp.receivers.NetworkStateReceiver;

import androidx.annotation.Nullable;

public class ConnectionService extends Service {
    private static final String TAG = "ConnectionService";
    private DoctorConnectionService doctorConnectionService;
    private NetworkStateReceiver networkStateReceiver;

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "ConnectionService created");

        // 初始化医生端连接服务
        doctorConnectionService = new DoctorConnectionService(this);

        // 注册网络状态接收器
        networkStateReceiver = new NetworkStateReceiver(doctorConnectionService);
        IntentFilter filter = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
        registerReceiver(networkStateReceiver, filter);

        // 添加连接监听器
        doctorConnectionService.addConnectionListener(new DoctorConnectionService.ConnectionListener() {
            @Override
            public void onConnectionStatusChange(DoctorConnectionService.ConnectionStatus status) {
                Log.d(TAG, "Connection status changed: " + status);
            }

            @Override
            public void onConnected() {
                Log.d(TAG, "Connected to doctor server");
            }

            @Override
            public void onDisconnected() {
                Log.d(TAG, "Disconnected from doctor server");
            }

            @Override
            public void onError(Throwable error) {
                Log.e(TAG, "Connection error: " + error.getMessage());
            }

            @Override
            public void onReconnecting(int attempt, long delay) {
                Log.d(TAG, "Reconnecting... Attempt " + attempt + ", delay " + delay + "ms");
            }

            @Override
            public void onMaxReconnectAttemptsReached() {
                Log.d(TAG, "Max reconnect attempts reached");
            }
        });

        // 连接到医生端
        doctorConnectionService.connect();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "ConnectionService started");
        return START_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        // 不支持绑定
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "ConnectionService destroyed");

        // 取消注册网络状态接收器
        if (networkStateReceiver != null) {
            unregisterReceiver(networkStateReceiver);
            networkStateReceiver.clearConnectionService();
            networkStateReceiver = null;
        }

        // 断开与医生端的连接
        if (doctorConnectionService != null) {
            doctorConnectionService.disconnect();
            doctorConnectionService = null;
        }
    }

    public DoctorConnectionService getDoctorConnectionService() {
        return doctorConnectionService;
    }
}
