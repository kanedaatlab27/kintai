package com.example.kintai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final AttendanceRepository attendanceRepo;
    private final DailyApplicationRepository dailyRepo;
    private final ReportService reportService;
    private final UserInviteRepository inviteRepo;
    private final InviteMailService inviteMailService;
    private final UserRepository userRepo;
    private final String baseUrl;

    public AdminController(AttendanceRepository attendanceRepo,
                           DailyApplicationRepository dailyRepo,
                           ReportService reportService,
                           UserInviteRepository inviteRepo,
                           InviteMailService inviteMailService,
                           UserRepository userRepo,
                           @Value("${app.base-url:http://localhost:8080}") String baseUrl) {
        this.attendanceRepo = attendanceRepo;
        this.dailyRepo = dailyRepo;
        this.reportService = reportService;
        this.inviteRepo = inviteRepo;
        this.inviteMailService = inviteMailService;
        this.userRepo = userRepo;
        this.baseUrl = baseUrl;
    }

    @GetMapping
    public String admin(@RequestParam(required = false) Supervisor supervisor,
                        @RequestParam(required = false) Long userId,
                        Model model) {
        List<SupervisorPending> supervisorPendings = java.util.Arrays.stream(Supervisor.values())
                .map(s -> {
                    List<User> under = userRepo.findByRoleAndSupervisorOrderByDisplayNameAsc(Role.WORKER, s);
                    long pending = under.stream()
                            .mapToLong(u -> dailyRepo.countByStatusAndUserId(ApplicationStatus.SUBMITTED, u.getId()))
                            .sum();
                    return new SupervisorPending(s, pending);
                })
                .toList();

        List<User> workersUnder = supervisor != null
                ? userRepo.findByRoleAndSupervisorOrderByDisplayNameAsc(Role.WORKER, supervisor)
                : List.of();
        List<WorkerPending> workerPendings = workersUnder.stream()
                .map(u -> new WorkerPending(u, dailyRepo.countByStatusAndUserId(ApplicationStatus.SUBMITTED, u.getId())))
                .toList();

        User selectedWorker = null;
        List<DailyApplication> applications = List.of();
        if (supervisor != null) {
            if (userId != null) {
                selectedWorker = workersUnder.stream()
                        .filter(u -> u.getId().equals(userId))
                        .findFirst()
                        .orElse(null);
                applications = selectedWorker != null
                        ? dailyRepo.findByStatusAndUserIdOrderByWorkDateDesc(ApplicationStatus.SUBMITTED, userId)
                        : List.of();
            } else {
                List<Long> ids = workersUnder.stream().map(User::getId).toList();
                applications = ids.isEmpty()
                        ? List.of()
                        : dailyRepo.findByStatusAndUserIdInOrderByWorkDateDesc(ApplicationStatus.SUBMITTED, ids);
            }
        }

        model.addAttribute("supervisorPendings", supervisorPendings);
        model.addAttribute("selectedSupervisor", supervisor);
        model.addAttribute("workerPendings", workerPendings);
        model.addAttribute("selectedUserId", selectedWorker != null ? selectedWorker.getId() : null);
        model.addAttribute("selectedWorker", selectedWorker);
        model.addAttribute("applications", applications);
        model.addAttribute("invites", inviteRepo.findAllByOrderByCreatedAtDesc());
        model.addAttribute("inviteBaseUrl", inviteBaseUrl());
        return "admin";
    }

    @Transactional
    @PostMapping("/invites")
    public String invite(@RequestParam String email, RedirectAttributes redirectAttributes) {
        String to = email.trim();
        if (!to.contains("@") || to.length() < 3) {
            redirectAttributes.addFlashAttribute("inviteError", "正しいメールアドレスを入力してください");
            return "redirect:/admin";
        }

        // 同じ宛先の未使用招待は作り直す（古いURLは無効）
        inviteRepo.deleteByEmailAndUsedAtIsNull(to);

        UserInvite invite = new UserInvite();
        invite.setEmail(to);
        invite.setToken(UUID.randomUUID().toString());
        invite.setCreatedAt(LocalDateTime.now());
        invite.setExpiresAt(LocalDateTime.now().plusHours(72));
        inviteRepo.save(invite);

        String inviteUrl = inviteBaseUrl() + "/initial-setup?token=" + invite.getToken();
        boolean sent = inviteMailService.sendInvite(to, inviteUrl);

        redirectAttributes.addFlashAttribute("inviteUrl", inviteUrl);
        if (sent) {
            redirectAttributes.addFlashAttribute("inviteMessage", "招待メールを送信しました: " + to);
        } else {
            redirectAttributes.addFlashAttribute("inviteMessage",
                    "招待を作成しました（メール送信は未設定または失敗したため、下記URLを直接共有してください）: " + to);
        }
        return "redirect:/admin";
    }

    /** 管理者用 勤怠一覧: 担当者ごと（すべて可）+ シフト予定に基づく9:45未出勤アラート */
    @GetMapping("/attendance")
    public String attendanceList(@RequestParam(required = false) Supervisor supervisor, Model model) {
        ZoneId tokyo = ZoneId.of("Asia/Tokyo");
        LocalDate today = LocalDate.now(tokyo);
        LocalDateTime start = today.atStartOfDay();
        LocalDateTime end = today.plusDays(1).atStartOfDay();

        List<Attendance> allRecords = attendanceRepo
                .findByClockInGreaterThanEqualAndClockInLessThan(start, end);
        Set<Long> clockedUserIds = allRecords.stream()
                .map(a -> a.getUser().getId())
                .collect(Collectors.toSet());

        // シフト表（申請中・承認済みの出勤）にいる人だけをアラート対象にする
        List<User> allScheduledToday = dailyRepo.findScheduledOn(
                        today,
                        EnumSet.of(ApplicationStatus.SUBMITTED, ApplicationStatus.APPROVED),
                        WorkType.SHIFT_9H)
                .stream()
                .map(DailyApplication::getUser)
                .toList();

        boolean alertActive = !LocalTime.now(tokyo).isBefore(LocalTime.of(9, 45));
        List<User> allMissingWorkers = alertActive
                ? allScheduledToday.stream()
                        .filter(u -> !clockedUserIds.contains(u.getId()))
                        .toList()
                : List.of();

        // 担当者チップ用：未出勤がいる担当者
        Set<Supervisor> alertSupervisors = allMissingWorkers.stream()
                .map(User::getSupervisor)
                .filter(s -> s != null)
                .collect(Collectors.toSet());
        boolean alertAll = !allMissingWorkers.isEmpty();

        List<Attendance> records = allRecords.stream()
                .filter(a -> matchesSupervisor(a.getUser(), supervisor))
                .toList();
        List<User> scheduledToday = allScheduledToday.stream()
                .filter(u -> matchesSupervisor(u, supervisor))
                .toList();
        List<User> missingWorkers = allMissingWorkers.stream()
                .filter(u -> matchesSupervisor(u, supervisor))
                .toList();

        model.addAttribute("today", today);
        model.addAttribute("records", records);
        model.addAttribute("missingWorkers", missingWorkers);
        model.addAttribute("alertActive", alertActive);
        model.addAttribute("scheduledCount", scheduledToday.size());
        model.addAttribute("supervisors", Supervisor.values());
        model.addAttribute("selectedSupervisor", supervisor);
        model.addAttribute("alertSupervisors", alertSupervisors);
        model.addAttribute("alertAll", alertAll);
        return "attendance-list";
    }

    private static boolean matchesSupervisor(User user, Supervisor supervisor) {
        if (supervisor == null) {
            return true;
        }
        return user.getSupervisor() == supervisor;
    }

    @GetMapping("/reports")
    public String reports(@RequestParam(required = false) String month, Model model) {
        YearMonth ym = (month == null || month.isBlank()) ? YearMonth.now() : YearMonth.parse(month);
        model.addAttribute("yearMonth", ym);
        model.addAttribute("prevMonth", ym.minusMonths(1).toString());
        model.addAttribute("nextMonth", ym.plusMonths(1).toString());
        model.addAttribute("rows", reportService.monthlyReport(ym));
        return "report";
    }

    @PostMapping("/daily/{id}/approve")
    public String approveDaily(@PathVariable Long id,
                               @RequestParam(required = false) Supervisor supervisor,
                               @RequestParam(required = false) Long userId) {
        doApprove(id);
        StringBuilder redirect = new StringBuilder("redirect:/admin");
        boolean first = true;
        if (supervisor != null) {
            redirect.append(first ? "?" : "&").append("supervisor=").append(supervisor.name());
            first = false;
        }
        if (userId != null) {
            redirect.append(first ? "?" : "&").append("userId=").append(userId);
        }
        return redirect.toString();
    }

    /** 画面遷移なし承認用：承認だけ行い、204を返す（行の削除は画面側） */
    @PostMapping(value = "/daily/{id}/approve", headers = "X-Requested-With=XMLHttpRequest")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void approveDailyAjax(@PathVariable Long id) {
        doApprove(id);
    }

    private void doApprove(Long id) {
        dailyRepo.findById(id).ifPresent(app -> {
            if (app.getStatus() == ApplicationStatus.SUBMITTED) {
                app.setStatus(ApplicationStatus.APPROVED);
                dailyRepo.save(app);
            }
        });
    }
    private String inviteBaseUrl() {
        if (baseUrl == null || baseUrl.isBlank()) {
            return "http://localhost:8080";
        }
        return baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }
}
