package com.example.patientapp.models;

import org.json.JSONException;
import org.json.JSONObject;

public class BaseResponse {
    private final String requestId;
    private final long timestamp;
    private final String status;
    private final String message;
    private final JSONObject data;
    private final String errorCode;

    private BaseResponse(Builder builder) {
        this.requestId = builder.requestId;
        this.timestamp = builder.timestamp;
        this.status = builder.status;
        this.message = builder.message;
        this.data = builder.data;
        this.errorCode = builder.errorCode;
    }

    public String getRequestId() {
        return requestId;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public JSONObject getData() {
        return data;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public boolean isSuccess() {
        return "success".equals(status);
    }

    public JSONObject toJson() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("requestId", requestId);
        json.put("timestamp", timestamp);
        json.put("status", status);
        if (message != null) {
            json.put("message", message);
        }
        if (data != null) {
            json.put("data", data);
        }
        if (errorCode != null) {
            json.put("errorCode", errorCode);
        }
        return json;
    }

    public static BaseResponse fromJson(JSONObject json) throws JSONException {
        Builder builder = new Builder()
                .requestId(json.getString("requestId"))
                .timestamp(json.getLong("timestamp"))
                .status(json.getString("status"));

        if (json.has("message")) {
            builder.message(json.getString("message"));
        }
        if (json.has("data")) {
            builder.data(json.getJSONObject("data"));
        }
        if (json.has("errorCode")) {
            builder.errorCode(json.getString("errorCode"));
        }

        return builder.build();
    }

    public static class Builder {
        private String requestId;
        private long timestamp = System.currentTimeMillis();
        private String status;
        private String message;
        private JSONObject data;
        private String errorCode;

        public Builder() {
            this.status = "success";
        }

        public Builder requestId(String requestId) {
            this.requestId = requestId;
            return this;
        }

        public Builder timestamp(long timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public Builder status(String status) {
            this.status = status;
            return this;
        }

        public Builder message(String message) {
            this.message = message;
            return this;
        }

        public Builder data(JSONObject data) {
            this.data = data;
            return this;
        }

        public Builder errorCode(String errorCode) {
            this.errorCode = errorCode;
            return this;
        }

        public Builder success() {
            this.status = "success";
            return this;
        }

        public Builder error() {
            this.status = "error";
            return this;
        }

        public BaseResponse build() {
            return new BaseResponse(this);
        }
    }
}
