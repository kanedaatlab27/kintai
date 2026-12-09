package com.example.kintai;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

@ControllerAdvice
public class CurrentUserAdvice {
    private static final ZoneId TOKYO = ZoneId.of("Asia/Tokyo");

    private final DailyApplicationRepository dailyRepo;
    private final AttendanceRepository attendanceRepo;

    public CurrentUserAdvice(DailyApplicationRepository dailyRepo, AttendanceRepository attendanceRepo) {
        this.dailyRepo = dailyRepo;
        this.attendanceRepo = attendanceRepo;
    }

    @ModelAttribute("currentUser")
    public User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserDetails details) {
            return details.getUser();
        }
        return null;
    }

    @ModelAttribute("isAdmin")
    public boolean isAdmin() {
        User user = currentUser();
        return user != null && user.getRole() == Role.ADMIN;
    }

    /** 管理者向け：承認待ち件数 */
    @ModelAttribute("pendingCount")
    public long pendingCount() {
        if (!isAdmin()) {
            return 0;
        }
        return dailyRepo.countByStatus(ApplicationStatus.SUBMITTED);
    }

    /**
     * 管理者向け：シフト予定なのに未出勤の人数（9:45以降）。
     * ナビの「勤怠一覧」「管理」アラートに使う。
     */
    @ModelAttribute("missingAttendanceCount")
    public long missingAttendanceCount() {
        if (!isAdmin()) {
            return 0;
        }
        LocalTime now = LocalTime.now(TOKYO);
        if (now.isBefore(LocalTime.of(9, 45))) {
            return 0;
        }
        LocalDate today = LocalDate.now(TOKYO);
        LocalDateTime start = today.atStartOfDay();
        LocalDateTime end = today.plusDays(1).atStartOfDay();

        Set<Long> clockedUserIds = attendanceRepo
                .findByClockInGreaterThanEqualAndClockInLessThan(start, end)
                .stream()
                .map(a -> a.getUser().getId())
                .collect(Collectors.toSet());

        return dailyRepo.findScheduledOn(
                        today,
                        EnumSet.of(ApplicationStatus.SUBMITTED, ApplicationStatus.APPROVED),
                        WorkType.SHIFT_9H)
                .stream()
                .map(DailyApplication::getUser)
                .filter(u -> !clockedUserIds.contains(u.getId()))
                .count();
    }
}
