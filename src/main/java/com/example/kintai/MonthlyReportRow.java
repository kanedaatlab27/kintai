package com.example.kintai;

public class MonthlyReportRow {
    private final String displayName;
    private final long workDays;
    private final long totalMinutes;

    public MonthlyReportRow(String displayName, long workDays, long totalMinutes) {
        this.displayName = displayName;
        this.workDays = workDays;
        this.totalMinutes = totalMinutes;
    }

    public String getDisplayName() { return displayName; }
    public long getWorkDays() { return workDays; }
    public long getTotalMinutes() { return totalMinutes; }

    public String getTotalHoursLabel() {
        long hours = totalMinutes / 60;
        long mins = totalMinutes % 60;
        return hours + "時間" + mins + "分";
    }
}
