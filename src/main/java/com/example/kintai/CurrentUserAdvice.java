package com.example.kintai;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class CurrentUserAdvice {
    private final DailyApplicationRepository dailyRepo;
    private final MissingAttendanceService missingAttendanceService;

    public CurrentUserAdvice(DailyApplicationRepository dailyRepo,
                             MissingAttendanceService missingAttendanceService) {
        this.dailyRepo = dailyRepo;
        this.missingAttendanceService = missingAttendanceService;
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

    /** 管理者向け：未出勤人数（開始15分前を過ぎたシフト予定） */
    @ModelAttribute("missingAttendanceCount")
    public long missingAttendanceCount() {
        if (!isAdmin()) {
            return 0;
        }
        return missingAttendanceService.findMissingWorkers().size();
    }
}
