package com.example.kintai;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDateTime;

@Controller
public class AttendanceController {
    private final AttendanceRepository repo;

    public AttendanceController(AttendanceRepository repo) {
        this.repo = repo;
    }

    /** 稼働者向け打刻画面（一覧は出さない） */
    @GetMapping("/")
    public String index(Model model) {
        User user = SecurityUtils.requireCurrentUser();
        boolean working = repo.findFirstByUserAndClockOutIsNullOrderByClockInDesc(user).isPresent();
        model.addAttribute("working", working);
        return "index";
    }

    @PostMapping("/clock-in")
    public String clockIn(@RequestParam(required = false) Double lat,
                          @RequestParam(required = false) Double lng,
                          RedirectAttributes redirectAttributes) {
        if (!hasLocation(lat, lng)) {
            return "redirect:/?geo";
        }
        User user = SecurityUtils.requireCurrentUser();
        if (repo.findFirstByUserAndClockOutIsNullOrderByClockInDesc(user).isEmpty()) {
            Attendance a = new Attendance();
            a.setUser(user);
            a.setClockIn(LocalDateTime.now());
            a.setClockInLat(lat);
            a.setClockInLng(lng);
            repo.save(a);
            redirectAttributes.addFlashAttribute("punchMessage", "今日も一日頑張ろう！");
            redirectAttributes.addFlashAttribute("punchKind", "in");
        }
        return "redirect:/";
    }

    @PostMapping("/clock-out")
    public String clockOut(@RequestParam(required = false) Double lat,
                           @RequestParam(required = false) Double lng,
                           RedirectAttributes redirectAttributes) {
        return closeAttendance(lat, lng, false,
                "今日も一日お疲れさまでした。", "out", redirectAttributes);
    }

    /** 早退：退勤として閉じるが、早退フラグを付けて区別する */
    @PostMapping("/early-leave")
    public String earlyLeave(@RequestParam(required = false) Double lat,
                             @RequestParam(required = false) Double lng,
                             RedirectAttributes redirectAttributes) {
        return closeAttendance(lat, lng, true,
                "早退しました。お疲れさまでした。", "early", redirectAttributes);
    }

    private String closeAttendance(Double lat, Double lng, boolean earlyLeave,
                                   String message, String kind,
                                   RedirectAttributes redirectAttributes) {
        if (!hasLocation(lat, lng)) {
            return "redirect:/?geo";
        }
        User user = SecurityUtils.requireCurrentUser();
        repo.findFirstByUserAndClockOutIsNullOrderByClockInDesc(user)
            .ifPresent(a -> {
                a.setClockOut(LocalDateTime.now());
                a.setClockOutLat(lat);
                a.setClockOutLng(lng);
                a.setAutoClockOut(false);
                a.setEarlyLeave(earlyLeave);
                repo.save(a);
                redirectAttributes.addFlashAttribute("punchMessage", message);
                redirectAttributes.addFlashAttribute("punchKind", kind);
            });
        return "redirect:/";
    }

    private static boolean hasLocation(Double lat, Double lng) {
        return lat != null && lng != null
                && !lat.isNaN() && !lng.isNaN()
                && lat >= -90 && lat <= 90
                && lng >= -180 && lng <= 180;
    }
}
