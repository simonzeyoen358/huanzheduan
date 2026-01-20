package com.example.patientapp.services;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.util.Log;

import androidx.annotation.NonNull;

import com.example.patientapp.models.BaseRequest;
import com.example.patientapp.models.BaseResponse;
import com.example.patientapp.models.DoctorMessage;
import com.example.patientapp.models.PatientMessage;
import com.example.patientapp.models.PrescriptionData;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okio.ByteString;

public class DoctorConnectionService {
    private static final String TAG = "DoctorConnectionService";
    private static final String DOCTOR_SERVER_IP = "10.0.2.2";
    private static final int DOCTOR_SERVER_PORT = 3000;
    private static final String BASE_URL = "http://" + DOCTOR_SERVER_IP + ":" + DOCTOR_SERVER_PORT;
    private static final String WS_URL = "ws://" + DOCTOR_SERVER_IP + ":" + DOCTOR_SERVER_PORT;

    // 连接状态枚举
    public enum ConnectionStatus {
        DISCONNECTED, CONNECTING, CONNECTED, ERROR
    }

    // 网络状态枚举
    public enum NetworkStatus {
        ONLINE, OFFLINE, UNKNOWN
    }

    private final Context context;
    private final OkHttpClient httpClient;
    private WebSocket webSocket;
    private ConnectionStatus connectionStatus;
    private NetworkStatus networkStatus;
    private final List<ConnectionListener> connectionListeners;
    private final List<MessageListener> messageListeners;
    private final List<NetworkStatusListener> networkStatusListeners;
    private final List<PatientMessage> messageQueue;
    private final ExecutorService executorService;
    private final ScheduledExecutorService scheduledExecutorService;
    private ScheduledFuture<?> reconnectTask;
    private int reconnectAttempt;
    private static final int MAX_RECONNECT_ATTEMPTS = 5;
    private static final int INITIAL_RECONNECT_DELAY = 1000;
    private static final int MAX_RECONNECT_DELAY = 30000;

    public DoctorConnectionService(Context context) {
        this.context = context;
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
        this.connectionStatus = ConnectionStatus.DISCONNECTED;
        this.networkStatus = checkNetworkStatus();
        this.connectionListeners = new ArrayList<>();
        this.messageListeners = new ArrayList<>();
        this.networkStatusListeners = new ArrayList<>();
        this.messageQueue = new ArrayList<>();
        this.executorService = Executors.newFixedThreadPool(3);
        this.scheduledExecutorService = Executors.newScheduledThreadPool(1);
        this.reconnectAttempt = 0;
    }

    // 检查网络状态
    private NetworkStatus checkNetworkStatus() {
        ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo activeNetwork = connectivityManager.getActiveNetworkInfo();
        if (activeNetwork != null && activeNetwork.isConnected()) {
            return NetworkStatus.ONLINE;
        } else {
            return NetworkStatus.OFFLINE;
        }
    }

    // 连接到医生端
    public void connect() {
        if (connectionStatus == ConnectionStatus.CONNECTING || connectionStatus == ConnectionStatus.CONNECTED) {
            return;
        }

        setConnectionStatus(ConnectionStatus.CONNECTING);

        // 检查网络状态
        if (networkStatus != NetworkStatus.ONLINE) {
            setConnectionStatus(ConnectionStatus.ERROR);
            notifyError(new IOException("No network connection"));
            return;
        }

        // 创建WebSocket连接
        Request request = new Request.Builder().url(WS_URL).build();
        webSocket = httpClient.newWebSocket(request, new WebSocketListener() {
            @Override
            public void onOpen(@NonNull WebSocket webSocket, @NonNull Response response) {
                setConnectionStatus(ConnectionStatus.CONNECTED);
                reconnectAttempt = 0;
                notifyConnected();
                sendMessageQueue();
            }

            @Override
            public void onMessage(@NonNull WebSocket webSocket, @NonNull String text) {
                handleMessage(text);
            }

            @Override
            public void onMessage(@NonNull WebSocket webSocket, @NonNull ByteString bytes) {
                handleMessage(bytes.utf8());
            }

            @Override
            public void onClosing(@NonNull WebSocket webSocket, int code, @NonNull String reason) {
                webSocket.close(1000, null);
                setConnectionStatus(ConnectionStatus.DISCONNECTED);
                notifyDisconnected();
                attemptReconnect();
            }

            @Override
            public void onFailure(@NonNull WebSocket webSocket, @NonNull Throwable t, Response response) {
                setConnectionStatus(ConnectionStatus.ERROR);
                notifyError(t);
                attemptReconnect();
            }
        });
    }

    // 断开连接
    public void disconnect() {
        if (webSocket != null) {
            webSocket.close(1000, "User disconnected");
            webSocket = null;
        }

        if (reconnectTask != null) {
            reconnectTask.cancel(true);
            reconnectTask = null;
        }

        setConnectionStatus(ConnectionStatus.DISCONNECTED);
        notifyDisconnected();
    }

    // 尝试重新连接
    private void attemptReconnect() {
        if (reconnectAttempt >= MAX_RECONNECT_ATTEMPTS) {
            notifyMaxReconnectAttemptsReached();
            return;
        }

        reconnectAttempt++;
        long delay = Math.min(INITIAL_RECONNECT_DELAY * (long) Math.pow(2, reconnectAttempt - 1), MAX_RECONNECT_DELAY);
        notifyReconnecting(reconnectAttempt, delay);

        reconnectTask = scheduledExecutorService.schedule(() -> {
            connect();
        }, delay, TimeUnit.MILLISECONDS);
    }

    // 处理接收到的消息
    private void handleMessage(String messageText) {
        try {
            JSONObject message = new JSONObject(messageText);
            String type = message.getString("type");

            switch (type) {
                case "doctorMessage":
                    DoctorMessage doctorMessage = DoctorMessage.fromJson(message);
                    notifyDoctorMessage(doctorMessage);
                    break;
                case "prescription":
                    PrescriptionData prescription = PrescriptionData.fromJson(message);
                    notifyPrescription(prescription);
                    break;
                case "response":
                    BaseResponse response = BaseResponse.fromJson(message);
                    notifyResponse(response);
                    break;
                default:
                    notifyMessage(messageText);
                    break;
            }
        } catch (JSONException e) {
            Log.e(TAG, "Error parsing message: " + e.getMessage());
            notifyError(e);
        }
    }

    // 发送消息到医生端
    public void sendMessage(PatientMessage message) {
        if (connectionStatus == ConnectionStatus.CONNECTED && webSocket != null) {
            try {
                JSONObject jsonMessage = message.toJson();
                webSocket.send(jsonMessage.toString());
                notifyMessageSent(message);
            } catch (JSONException e) {
                Log.e(TAG, "Error sending message: " + e.getMessage());
                notifyError(e);
            }
        } else {
            messageQueue.add(message);
            notifyMessageQueued(message);
            if (connectionStatus != ConnectionStatus.CONNECTING) {
                connect();
            }
        }
    }

    // 发送消息队列
    private void sendMessageQueue() {
        List<PatientMessage> messagesToSend = new ArrayList<>(messageQueue);
        messageQueue.clear();

        for (PatientMessage message : messagesToSend) {
            sendMessage(message);
        }
    }

    // 发送HTTP请求 - 基础方法
    private void sendHttpRequest(String endpoint, BaseRequest request, HttpCallback callback) {
        executorService.execute(() -> {
            try {
                URL url = new URL(BASE_URL + endpoint);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setRequestProperty("Content-Type", "application/json");
                connection.setDoOutput(true);
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(30000);

                // 发送请求体
                OutputStream os = connection.getOutputStream();
                JSONObject jsonRequest = request.toJson();
                os.write(jsonRequest.toString().getBytes());
                os.flush();
                os.close();

                // 读取响应
                int responseCode = connection.getResponseCode();
                BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                String inputLine;
                StringBuilder response = new StringBuilder();

                while ((inputLine = in.readLine()) != null) {
                    response.append(inputLine);
                }
                in.close();

                JSONObject jsonResponse = new JSONObject(response.toString());
                BaseResponse baseResponse = BaseResponse.fromJson(jsonResponse);
                callback.onSuccess(baseResponse);
            } catch (SocketTimeoutException e) {
                callback.onError(new IOException("Connection timeout", e));
            } catch (Exception e) {
                callback.onError(e);
            }
        });
    }

    // 发送健康数据
    public void sendHealthData(String patientId, JSONObject healthData, HttpCallback callback) {
        BaseRequest request = new BaseRequest.Builder()
                .requestId(generateRequestId())
                .action("healthData")
                .data(healthData)
                .build();
        sendHttpRequest("/api/healthData", request, callback);
    }

    // 获取处方
    public void getPrescriptions(String patientId, HttpCallback callback) {
        JSONObject data = new JSONObject();
        try {
            data.put("patientId", patientId);
        } catch (JSONException e) {
            callback.onError(e);
            return;
        }

        BaseRequest request = new BaseRequest.Builder()
                .requestId(generateRequestId())
                .action("prescriptions")
                .data(data)
                .build();
        sendHttpRequest("/api/prescriptions", request, callback);
    }

    // 获取医生列表
    public void getDoctors(HttpCallback callback) {
        BaseRequest request = new BaseRequest.Builder()
                .requestId(generateRequestId())
                .action("doctors")
                .data(new JSONObject())
                .build();
        sendHttpRequest("/api/doctors", request, callback);
    }

    // 生成请求ID
    private String generateRequestId() {
        return "req_" + System.currentTimeMillis() + "_" + (int) (Math.random() * 10000);
    }

    // 设置连接状态
    private void setConnectionStatus(ConnectionStatus status) {
        connectionStatus = status;
        notifyConnectionStatusChange(status);
    }

    // 更新网络状态
    public void updateNetworkStatus() {
        NetworkStatus newStatus = checkNetworkStatus();
        if (networkStatus != newStatus) {
            networkStatus = newStatus;
            notifyNetworkStatusChange(newStatus);

            // 网络恢复时自动重连
            if (newStatus == NetworkStatus.ONLINE && connectionStatus == ConnectionStatus.DISCONNECTED) {
                connect();
            }
        }
    }



    // 清除消息队列
    public void clearMessageQueue() {
        messageQueue.clear();
    }

    // 获取消息队列长度
    public int getMessageQueueLength() {
        return messageQueue.size();
    }

    // 监听器接口
    public interface ConnectionListener {
        void onConnectionStatusChange(ConnectionStatus status);
        void onConnected();
        void onDisconnected();
        void onError(Throwable error);
        void onReconnecting(int attempt, long delay);
        void onMaxReconnectAttemptsReached();
    }

    public interface MessageListener {
        void onMessage(String message);
        void onDoctorMessage(DoctorMessage message);
        void onPrescription(PrescriptionData prescription);
        void onResponse(BaseResponse response);
        void onMessageSent(PatientMessage message);
        void onMessageQueued(PatientMessage message);
    }

    public interface NetworkStatusListener {
        void onNetworkStatusChange(NetworkStatus status);
    }

    public interface HttpCallback {
        void onSuccess(BaseResponse response);
        void onError(Throwable error);
    }

    // 监听器注册方法
    public void addConnectionListener(ConnectionListener listener) {
        connectionListeners.add(listener);
    }

    public void removeConnectionListener(ConnectionListener listener) {
        connectionListeners.remove(listener);
    }

    public void addMessageListener(MessageListener listener) {
        messageListeners.add(listener);
    }

    public void removeMessageListener(MessageListener listener) {
        messageListeners.remove(listener);
    }

    public void addNetworkStatusListener(NetworkStatusListener listener) {
        networkStatusListeners.add(listener);
    }

    public void removeNetworkStatusListener(NetworkStatusListener listener) {
        networkStatusListeners.remove(listener);
    }

    // 监听器通知方法
    private void notifyConnectionStatusChange(ConnectionStatus status) {
        for (ConnectionListener listener : connectionListeners) {
            listener.onConnectionStatusChange(status);
        }
    }

    private void notifyConnected() {
        for (ConnectionListener listener : connectionListeners) {
            listener.onConnected();
        }
    }

    private void notifyDisconnected() {
        for (ConnectionListener listener : connectionListeners) {
            listener.onDisconnected();
        }
    }

    private void notifyError(Throwable error) {
        for (ConnectionListener listener : connectionListeners) {
            listener.onError(error);
        }
    }

    private void notifyReconnecting(int attempt, long delay) {
        for (ConnectionListener listener : connectionListeners) {
            listener.onReconnecting(attempt, delay);
        }
    }

    private void notifyMaxReconnectAttemptsReached() {
        for (ConnectionListener listener : connectionListeners) {
            listener.onMaxReconnectAttemptsReached();
        }
    }

    private void notifyMessage(String message) {
        for (MessageListener listener : messageListeners) {
            listener.onMessage(message);
        }
    }

    private void notifyDoctorMessage(DoctorMessage message) {
        for (MessageListener listener : messageListeners) {
            listener.onDoctorMessage(message);
        }
    }

    private void notifyPrescription(PrescriptionData prescription) {
        for (MessageListener listener : messageListeners) {
            listener.onPrescription(prescription);
        }
    }

    private void notifyResponse(BaseResponse response) {
        for (MessageListener listener : messageListeners) {
            listener.onResponse(response);
        }
    }

    private void notifyMessageSent(PatientMessage message) {
        for (MessageListener listener : messageListeners) {
            listener.onMessageSent(message);
        }
    }

    private void notifyMessageQueued(PatientMessage message) {
        for (MessageListener listener : messageListeners) {
            listener.onMessageQueued(message);
        }
    }

    private void notifyNetworkStatusChange(NetworkStatus status) {
        for (NetworkStatusListener listener : networkStatusListeners) {
            listener.onNetworkStatusChange(status);
        }
    }
}
