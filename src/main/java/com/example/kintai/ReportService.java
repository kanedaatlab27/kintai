package com.example.kintai;

import org.springframework.stereotype.Service;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {
    private final AttendanceRepository attendanceRepo;

    public ReportService(AttendanceRepository attendanceRepo) {
        this.attendanceRepo = attendanceRepo;
    }

    public List<MonthlyReportRow> monthlyReport(YearMonth ym) {
        LocalDateTime start = ym.atDay(1).atStartOfDay();
        LocalDateTime end = ym.plusMonths(1).atDay(1).atStartOfDay();
        List<Attendance> records = attendanceRepo.findByClockInGreaterThanEqualAndClockInLessThan(start, end);

        Map<Long, Agg> byUser = new LinkedHashMap<>();
        for (Attendance a : records) {
            User u = a.getUser();
            Agg agg = byUser.computeIfAbsent(u.getId(), id -> new Agg(u.getDisplayName()));
            if (a.getClockOut() != null) {
                long minutes = Duration.between(a.getClockIn(), a.getClockOut()).toMinutes();
                if (minutes > 0) {
                    agg.totalMinutes += minutes;
                    agg.workDays += 1;
                }
            }
        }

        List<MonthlyReportRow> rows = new ArrayList<>();
        for (Agg agg : byUser.values()) {
            rows.add(new MonthlyReportRow(agg.displayName, agg.workDays, agg.totalMinutes));
        }
        return rows;
    }

    private static class Agg {
        final String displayName;
        long workDays;
        long totalMinutes;

        Agg(String displayName) {
            this.displayName = displayName;
        }
    }
}
