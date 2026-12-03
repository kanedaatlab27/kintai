package com.example.kintai;

public enum ApplicationStatus {
    DRAFT("未申請"),
    SUBMITTED("申請中"),
    APPROVED("承認済"),
    REJECTED("差戻し");

    private final String label;

    ApplicationStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
