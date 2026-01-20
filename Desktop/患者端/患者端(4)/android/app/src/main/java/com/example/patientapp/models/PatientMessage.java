package com.example.patientapp.models;

import org.json.JSONException;
import org.json.JSONObject;

public class PatientMessage {
    private final String patientId;
    private final String patientName;
    private final String message;
    private final long timestamp;
    private final String type;

    private PatientMessage(Builder builder) {
        this.patientId = builder.patientId;
        this.patientName = builder.patientName;
        this.message = builder.message;
        this.timestamp = builder.timestamp;
        this.type = builder.type;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getPatientName() {
        return patientName;
    }

    public String getMessage() {
        return message;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String getType() {
        return type;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("type", "patientMessage");
        json.put("patientId", patientId);
        json.put("patientName", patientName);
        json.put("message", message);
        json.put("timestamp", timestamp);
        json.put("messageType", type);
        return json;
    }

    public static PatientMessage fromJson(JSONObject json) throws JSONException {
        return new Builder()
                .patientId(json.getString("patientId"))
                .patientName(json.getString("patientName"))
                .message(json.getString("message"))
                .timestamp(json.getLong("timestamp"))
                .type(json.getString("messageType"))
                .build();
    }

    public static class Builder {
        private String patientId;
        private String patientName;
        private String message;
        private long timestamp = System.currentTimeMillis();
        private String type = "text";

        public Builder() {
        }

        public Builder patientId(String patientId) {
            this.patientId = patientId;
            return this;
        }

        public Builder patientName(String patientName) {
            this.patientName = patientName;
            return this;
        }

        public Builder message(String message) {
            this.message = message;
            return this;
        }

        public Builder timestamp(long timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public Builder type(String type) {
            this.type = type;
            return this;
        }

        public PatientMessage build() {
            return new PatientMessage(this);
        }
    }
}
