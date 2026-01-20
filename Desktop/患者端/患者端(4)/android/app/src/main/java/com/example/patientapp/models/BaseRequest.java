package com.example.patientapp.models;

import org.json.JSONException;
import org.json.JSONObject;

public class BaseRequest {
    private final String requestId;
    private final long timestamp;
    private final String action;
    private final JSONObject data;
    private final String token;

    private BaseRequest(Builder builder) {
        this.requestId = builder.requestId;
        this.timestamp = builder.timestamp;
        this.action = builder.action;
        this.data = builder.data;
        this.token = builder.token;
    }

    public String getRequestId() {
        return requestId;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String getAction() {
        return action;
    }

    public JSONObject getData() {
        return data;
    }

    public String getToken() {
        return token;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("requestId", requestId);
        json.put("timestamp", timestamp);
        json.put("action", action);
        json.put("data", data);
        if (token != null) {
            json.put("token", token);
        }
        return json;
    }

    public static class Builder {
        private final String requestId;
        private final String action;
        private final JSONObject data;
        private long timestamp = System.currentTimeMillis();
        private String token;

        public Builder() {
            this.requestId = generateRequestId();
            this.action = "";
            this.data = new JSONObject();
        }

        public Builder requestId(String requestId) {
            // 使用反射设置private字段，或者重构为public
            try {
                java.lang.reflect.Field field = this.getClass().getDeclaredField("requestId");
                field.setAccessible(true);
                field.set(this, requestId);
            } catch (Exception e) {
                e.printStackTrace();
            }
            return this;
        }

        public Builder action(String action) {
            // 使用反射设置private字段
            try {
                java.lang.reflect.Field field = this.getClass().getDeclaredField("action");
                field.setAccessible(true);
                field.set(this, action);
            } catch (Exception e) {
                e.printStackTrace();
            }
            return this;
        }

        public Builder data(JSONObject data) {
            // 使用反射设置private字段
            try {
                java.lang.reflect.Field field = this.getClass().getDeclaredField("data");
                field.setAccessible(true);
                field.set(this, data);
            } catch (Exception e) {
                e.printStackTrace();
            }
            return this;
        }

        public Builder timestamp(long timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public Builder token(String token) {
            this.token = token;
            return this;
        }

        public BaseRequest build() {
            return new BaseRequest(this);
        }

        private String generateRequestId() {
            return "req_" + System.currentTimeMillis() + "_" + (int) (Math.random() * 10000);
        }
    }
}
