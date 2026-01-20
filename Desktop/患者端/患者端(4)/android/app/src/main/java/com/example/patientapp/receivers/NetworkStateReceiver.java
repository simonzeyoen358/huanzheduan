package com.example.patientapp.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.util.Log;

import com.example.patientapp.services.DoctorConnectionService;

public class NetworkStateReceiver extends BroadcastReceiver {
    private static final String TAG = "NetworkStateReceiver";
    private DoctorConnectionService connectionService;

    public NetworkStateReceiver(DoctorConnectionService service) {
        this.connectionService = service;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (ConnectivityManager.CONNECTIVITY_ACTION.equals(intent.getAction())) {
            Log.d(TAG, "Network state changed");
            // 更新网络状态
            if (connectionService != null) {
                connectionService.updateNetworkStatus();
            }
        }
    }

    public void setConnectionService(DoctorConnectionService service) {
        this.connectionService = service;
    }

    public void clearConnectionService() {
        this.connectionService = null;
    }
}
