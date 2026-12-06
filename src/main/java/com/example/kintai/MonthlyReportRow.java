package com.example.kintai;

public class MonthlyReportRow {
    private final String displayName;
    private final long workDays;

    public MonthlyReportRow(String displayName, long workDays) {
        this.displayName = displayName;
        this.workDays = workDays;
    }

    public String getDisplayName() { return displayName; }
    public long getWorkDays() { return workDays; }
}
