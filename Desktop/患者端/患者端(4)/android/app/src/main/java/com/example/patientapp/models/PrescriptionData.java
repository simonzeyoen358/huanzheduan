package com.example.patientapp.models;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class PrescriptionData {
    private final String prescriptionId;
    private final String patientId;
    private final String doctorId;
    private final String doctorName;
    private final String createTime;
    private final List<Drug> drugs;
    private final String diagnosis;
    private final String notes;

    private PrescriptionData(Builder builder) {
        this.prescriptionId = builder.prescriptionId;
        this.patientId = builder.patientId;
        this.doctorId = builder.doctorId;
        this.doctorName = builder.doctorName;
        this.createTime = builder.createTime;
        this.drugs = builder.drugs;
        this.diagnosis = builder.diagnosis;
        this.notes = builder.notes;
    }

    public String getPrescriptionId() {
        return prescriptionId;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public String getCreateTime() {
        return createTime;
    }

    public List<Drug> getDrugs() {
        return drugs;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public String getNotes() {
        return notes;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("type", "prescription");
        json.put("prescriptionId", prescriptionId);
        json.put("patientId", patientId);
        json.put("doctorId", doctorId);
        json.put("doctorName", doctorName);
        json.put("createTime", createTime);

        JSONArray drugsArray = new JSONArray();
        for (Drug drug : drugs) {
            drugsArray.put(drug.toJson());
        }
        json.put("drugs", drugsArray);

        json.put("diagnosis", diagnosis);
        if (notes != null) {
            json.put("notes", notes);
        }

        return json;
    }

    public static PrescriptionData fromJson(JSONObject json) throws JSONException {
        Builder builder = new Builder()
                .prescriptionId(json.getString("prescriptionId"))
                .patientId(json.getString("patientId"))
                .doctorId(json.getString("doctorId"))
                .doctorName(json.getString("doctorName"))
                .createTime(json.getString("createTime"))
                .diagnosis(json.getString("diagnosis"));

        if (json.has("notes")) {
            builder.notes(json.getString("notes"));
        }

        JSONArray drugsArray = json.getJSONArray("drugs");
        List<Drug> drugs = new ArrayList<>();
        for (int i = 0; i < drugsArray.length(); i++) {
            drugs.add(Drug.fromJson(drugsArray.getJSONObject(i)));
        }
        builder.drugs(drugs);

        return builder.build();
    }

    // 药品类
    public static class Drug {
        private final String drugId;
        private final String drugName;
        private final String dosage;
        private final String frequency;
        private final String duration;
        private final String instructions;

        private Drug(Builder builder) {
            this.drugId = builder.drugId;
            this.drugName = builder.drugName;
            this.dosage = builder.dosage;
            this.frequency = builder.frequency;
            this.duration = builder.duration;
            this.instructions = builder.instructions;
        }

        public String getDrugId() {
            return drugId;
        }

        public String getDrugName() {
            return drugName;
        }

        public String getDosage() {
            return dosage;
        }

        public String getFrequency() {
            return frequency;
        }

        public String getDuration() {
            return duration;
        }

        public String getInstructions() {
            return instructions;
        }

        public JSONObject toJson() throws JSONException {
            JSONObject json = new JSONObject();
            json.put("drugId", drugId);
            json.put("drugName", drugName);
            json.put("dosage", dosage);
            json.put("frequency", frequency);
            json.put("duration", duration);
            if (instructions != null) {
                json.put("instructions", instructions);
            }
            return json;
        }

        public static Drug fromJson(JSONObject json) throws JSONException {
            Builder builder = new Builder()
                    .drugId(json.getString("drugId"))
                    .drugName(json.getString("drugName"))
                    .dosage(json.getString("dosage"))
                    .frequency(json.getString("frequency"))
                    .duration(json.getString("duration"));

            if (json.has("instructions")) {
                builder.instructions(json.getString("instructions"));
            }

            return builder.build();
        }

        public static class Builder {
            private String drugId;
            private String drugName;
            private String dosage;
            private String frequency;
            private String duration;
            private String instructions;

            public Builder() {
            }

            public Builder drugId(String drugId) {
                this.drugId = drugId;
                return this;
            }

            public Builder drugName(String drugName) {
                this.drugName = drugName;
                return this;
            }

            public Builder dosage(String dosage) {
                this.dosage = dosage;
                return this;
            }

            public Builder frequency(String frequency) {
                this.frequency = frequency;
                return this;
            }

            public Builder duration(String duration) {
                this.duration = duration;
                return this;
            }

            public Builder instructions(String instructions) {
                this.instructions = instructions;
                return this;
            }

            public Drug build() {
                return new Drug(this);
            }
        }
    }

    public static class Builder {
        private String prescriptionId;
        private String patientId;
        private String doctorId;
        private String doctorName;
        private String createTime;
        private List<Drug> drugs = new ArrayList<>();
        private String diagnosis;
        private String notes;

        public Builder() {
            this.prescriptionId = generatePrescriptionId();
            this.createTime = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
        }

        public Builder prescriptionId(String prescriptionId) {
            this.prescriptionId = prescriptionId;
            return this;
        }

        public Builder patientId(String patientId) {
            this.patientId = patientId;
            return this;
        }

        public Builder doctorId(String doctorId) {
            this.doctorId = doctorId;
            return this;
        }

        public Builder doctorName(String doctorName) {
            this.doctorName = doctorName;
            return this;
        }

        public Builder createTime(String createTime) {
            this.createTime = createTime;
            return this;
        }

        public Builder drugs(List<Drug> drugs) {
            this.drugs = drugs;
            return this;
        }

        public Builder addDrug(Drug drug) {
            this.drugs.add(drug);
            return this;
        }

        public Builder diagnosis(String diagnosis) {
            this.diagnosis = diagnosis;
            return this;
        }

        public Builder notes(String notes) {
            this.notes = notes;
            return this;
        }

        public PrescriptionData build() {
            return new PrescriptionData(this);
        }

        private String generatePrescriptionId() {
            return "pres_" + System.currentTimeMillis() + "_" + (int) (Math.random() * 10000);
        }
    }
}
