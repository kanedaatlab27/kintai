package com.example.kintai;

import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** シフト予定あり・開始＋猶予を過ぎても未打刻の稼働者 */
@Service
public class MissingAttendanceService {
    /** 開始時刻の何分前から未出勤警告するか（負値＝開始前） */
    private static final int GRACE_MINUTES = -15;

    private final DailyApplicationRepository dailyRepo;
    private final AttendanceRepository attendanceRepo;

    public MissingAttendanceService(DailyApplicationRepository dailyRepo,
                                    AttendanceRepository attendanceRepo) {
        this.dailyRepo = dailyRepo;
        this.attendanceRepo = attendanceRepo;
    }

    public List<User> findMissingWorkers() {
        LocalDate today = AppTime.today();
        LocalDateTime now = AppTime.now();
        LocalDateTime dayStart = today.atStartOfDay();
        LocalDateTime dayEnd = today.plusDays(1).atStartOfDay();

        Set<Long> clockedUserIds = attendanceRepo
                .findByClockInGreaterThanEqualAndClockInLessThan(dayStart, dayEnd)
                .stream()
                .map(a -> a.getUser().getId())
                .collect(Collectors.toSet());

        return dailyRepo.findScheduledOn(
                        today,
                        EnumSet.of(ApplicationStatus.SUBMITTED, ApplicationStatus.APPROVED),
                        WorkType.SHIFT_9H)
                .stream()
                .filter(app -> isPastGrace(app, now) && !clockedUserIds.contains(app.getUser().getId()))
                .map(DailyApplication::getUser)
                .distinct()
                .toList();
    }

    private static boolean isPastGrace(DailyApplication app, LocalDateTime now) {
        LocalTime start = app.getStartTime() != null
                ? app.getStartTime()
                : WorkType.SHIFT_9H.getDefaultStart();
        if (start == null) {
            start = LocalTime.of(9, 0);
        }
        LocalDateTime due = app.getWorkDate().atTime(start).plusMinutes(GRACE_MINUTES);
        return now.isAfter(due);
    }
}
