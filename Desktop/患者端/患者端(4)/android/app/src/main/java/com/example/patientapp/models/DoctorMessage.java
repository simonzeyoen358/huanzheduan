package com.example.patientapp.models;

import org.json.JSONException;
import org.json.JSONObject;

public class DoctorMessage {
    private final String doctorId;
    private final String doctorName;
    private final String message;
    private final long timestamp;
    private final String type;

    private DoctorMessage(Builder builder) {
        this.doctorId = builder.doctorId;
        this.doctorName = builder.doctorName;
        this.message = builder.message;
        this.timestamp = builder.timestamp;
        this.type = builder.type;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public String getDoctorName() {
        return doctorName;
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
        json.put("type", "doctorMessage");
        json.put("doctorId", doctorId);
        json.put("doctorName", doctorName);
        json.put("message", message);
        json.put("timestamp", timestamp);
        json.put("type", type);
        return json;
    }

    public static DoctorMessage fromJson(JSONObject json) throws JSONException {
        return new Builder()
                .doctorId(json.getString("doctorId"))
                .doctorName(json.getString("doctorName"))
                .message(json.getString("message"))
                .timestamp(json.getLong("timestamp"))
                .type(json.getString("type"))
                .build();
    }

    public static class Builder {
        private String doctorId;
        private String doctorName;
        private String message;
        private long timestamp = System.currentTimeMillis();
        private String type = "text";

        public Builder() {
        }

        public Builder doctorId(String doctorId) {
            this.doctorId = doctorId;
            return this;
        }

        public Builder doctorName(String doctorName) {
            this.doctorName = doctorName;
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

        public DoctorMessage build() {
            return new DoctorMessage(this);
        }
    }
}
