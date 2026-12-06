package com.example.kintai;

import java.time.LocalDate;

/** シフトカレンダーの1日分 */
public class CalendarDay {
    private final LocalDate date;
    private final boolean inMonth;
    private final boolean today;
    private final boolean selected;
    private final int scheduledCount;

    public CalendarDay(LocalDate date, boolean inMonth, boolean today, boolean selected, int scheduledCount) {
        this.date = date;
        this.inMonth = inMonth;
        this.today = today;
        this.selected = selected;
        this.scheduledCount = scheduledCount;
    }

    public LocalDate getDate() { return date; }
    public boolean isInMonth() { return inMonth; }
    public boolean isToday() { return today; }
    public boolean isSelected() { return selected; }
    public int getScheduledCount() { return scheduledCount; }
    public boolean hasSchedule() { return scheduledCount > 0; }
}
