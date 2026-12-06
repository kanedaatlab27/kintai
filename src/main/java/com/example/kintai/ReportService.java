package com.example.kintai;

import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
            // 退勤済み（手動・24:00自動退勤を含む）なら出勤日として数える
            if (a.getClockOut() == null || a.getClockIn() == null) {
                continue;
            }
            User u = a.getUser();
            Agg agg = byUser.computeIfAbsent(u.getId(), id -> new Agg(u.getDisplayName()));
            agg.workDates.add(a.getClockIn().toLocalDate());
        }

        List<MonthlyReportRow> rows = new ArrayList<>();
        for (Agg agg : byUser.values()) {
            rows.add(new MonthlyReportRow(agg.displayName, agg.workDates.size()));
        }
        return rows;
    }

    private static class Agg {
        final String displayName;
        final Set<LocalDate> workDates = new HashSet<>();

        Agg(String displayName) {
            this.displayName = displayName;
        }
    }
}
