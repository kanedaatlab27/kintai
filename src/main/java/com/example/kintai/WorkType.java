package com.example.kintai;

import java.time.LocalTime;

public enum WorkType {
    SHIFT_9H("出勤9h", LocalTime.of(9, 0), LocalTime.of(18, 0)),
    PUBLIC_HOLIDAY("公休", null, null);

    private final String label;
    private final LocalTime defaultStart;
    private final LocalTime defaultEnd;

    WorkType(String label, LocalTime defaultStart, LocalTime defaultEnd) {
        this.label = label;
        this.defaultStart = defaultStart;
        this.defaultEnd = defaultEnd;
    }

    public String getLabel() { return label; }
    public LocalTime getDefaultStart() { return defaultStart; }
    public LocalTime getDefaultEnd() { return defaultEnd; }
}
