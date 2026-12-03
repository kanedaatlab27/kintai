package com.example.kintai;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class CurrentUserAdvice {
    private final DailyApplicationRepository dailyRepo;

    public CurrentUserAdvice(DailyApplicationRepository dailyRepo) {
        this.dailyRepo = dailyRepo;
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
}
