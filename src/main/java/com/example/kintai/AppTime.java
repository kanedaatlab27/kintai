package com.example.kintai;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;

/** アプリ全体で日本時間を使う */
public final class AppTime {
    public static final ZoneId TOKYO = ZoneId.of("Asia/Tokyo");

    private AppTime() {}

    public static LocalDateTime now() {
        return LocalDateTime.now(TOKYO);
    }

    public static LocalDate today() {
        return LocalDate.now(TOKYO);
    }

    public static LocalTime timeNow() {
        return LocalTime.now(TOKYO);
    }

    public static YearMonth yearMonthNow() {
        return YearMonth.now(TOKYO);
    }
}
