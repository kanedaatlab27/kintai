package com.example.kintai;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
public class DailyController {
    private final DailyApplicationRepository repo;

    public DailyController(DailyApplicationRepository repo) {
        this.repo = repo;
    }

    @GetMapping("/daily")
    public String daily(@RequestParam(required = false) String month, Model model) {
        User user = SecurityUtils.requireCurrentUser();
        YearMonth ym = parseMonth(month);
        addMonthAttributes(model, ym);
        model.addAttribute("rows", buildRows(user, ym));
        model.addAttribute("workTypes", WorkType.values());
        return "daily";
    }

    @GetMapping("/daily/{date}/edit")
    public String edit(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       Model model) {
        User user = SecurityUtils.requireCurrentUser();
        DailyApplication app = repo.findByUserAndWorkDate(user, date).orElseGet(() -> blankApp(user, date));
        if (app.isLocked()) {
            return "redirect:/daily?month=" + YearMonth.from(date);
        }
        model.addAttribute("app", app);
        model.addAttribute("workTypes", WorkType.values());
        return "daily-edit";
    }

    /** シフト変更一覧：日次勤怠と同じ月表示。申請中・承認済みの日を選ぶ */
    @GetMapping("/daily/change")
    public String changeList(@RequestParam(required = false) String month, Model model) {
        User user = SecurityUtils.requireCurrentUser();
        YearMonth ym = parseMonth(month);
        addMonthAttributes(model, ym);
        model.addAttribute("rows", buildRows(user, ym));
        return "daily-change";
    }

    /** 申請中・承認済みの出勤日を選んだあとの画面：別日へ変更／公休にする */
    @GetMapping("/daily/change/{date}")
    public String changeDetail(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Model model) {
        User user = SecurityUtils.requireCurrentUser();
        DailyApplication app = repo.findByUserAndWorkDate(user, date).orElse(null);
        if (app == null || !app.isLocked() || app.getWorkType() == WorkType.PUBLIC_HOLIDAY) {
            return "redirect:/daily/change?month=" + YearMonth.from(date);
        }
        YearMonth ym = YearMonth.from(date);
        // 変更先は申請中・承認済み以外の日だけ（同じ月内）
        List<DailyRow> candidates = buildRows(user, ym).stream()
                .filter(row -> row.isEditable() && !row.getWorkDate().equals(date))
                .toList();
        addMonthAttributes(model, ym);
        model.addAttribute("app", app);
        model.addAttribute("candidates", candidates);
        return "daily-change-detail";
    }

    /** 申請中・承認済みの公休を出勤に変える（承認済みなら申請中に戻す） */
    @org.springframework.transaction.annotation.Transactional
    @PostMapping("/daily/change/{date}/to-work")
    public String changeToWork(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        User user = SecurityUtils.requireCurrentUser();
        DailyApplication app = repo.findByUserAndWorkDate(user, date).orElse(null);
        if (app != null && app.isLocked() && app.getWorkType() == WorkType.PUBLIC_HOLIDAY) {
            applyWorkType(app, WorkType.SHIFT_9H, null, null);
            reopenForReapproval(app);
            repo.save(app);
            return "redirect:/daily?month=" + YearMonth.from(date) + "&changed=1";
        }
        return "redirect:/daily/change?month=" + YearMonth.from(date);
    }

    /** 申請中・承認済みの出勤を公休に変える（承認済みなら申請中に戻す） */
    @org.springframework.transaction.annotation.Transactional
    @PostMapping("/daily/change/{date}/to-holiday")
    public String changeToHoliday(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        User user = SecurityUtils.requireCurrentUser();
        DailyApplication app = repo.findByUserAndWorkDate(user, date).orElse(null);
        if (app != null && app.isLocked() && app.getWorkType() != WorkType.PUBLIC_HOLIDAY) {
            applyWorkType(app, WorkType.PUBLIC_HOLIDAY, null, null);
            reopenForReapproval(app);
            repo.save(app);
            return "redirect:/daily?month=" + YearMonth.from(date) + "&changed=1";
        }
        return "redirect:/daily/change?month=" + YearMonth.from(date);
    }

    /**
     * 出勤を別日へ変更する。
     * 変更先は申請中・承認済み以外の日だけ。
     * 元の日は公休＋未申請、先の日は出勤＋申請中（再承認が必要）。
     */
    @org.springframework.transaction.annotation.Transactional
    @PostMapping("/daily/change/{date}/move")
    public String changeToAnotherDay(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate targetDate) {
        User user = SecurityUtils.requireCurrentUser();
        DailyApplication source = repo.findByUserAndWorkDate(user, date).orElse(null);
        if (source == null || !source.isLocked() || source.getWorkType() == WorkType.PUBLIC_HOLIDAY
                || targetDate == null || targetDate.equals(date)
                || !YearMonth.from(targetDate).equals(YearMonth.from(date))) {
            return "redirect:/daily/change/" + date;
        }
        DailyApplication target = repo.findByUserAndWorkDate(user, targetDate)
                .orElseGet(() -> blankApp(user, targetDate));
        if (target.isLocked()) {
            return "redirect:/daily/change/" + date;
        }
        applyWorkType(source, WorkType.PUBLIC_HOLIDAY, null, null);
        // 元日は承認キューに残さない
        source.setStatus(ApplicationStatus.DRAFT);
        repo.save(source);
        applyWorkType(target, WorkType.SHIFT_9H, null, null);
        // 先の日は必ず申請中（再承認）
        target.setStatus(ApplicationStatus.SUBMITTED);
        repo.save(target);
        return "redirect:/daily?month=" + YearMonth.from(date) + "&changed=1";
    }

    /** 承認済みを内容変更したら、管理者の再承認が必要になるよう申請中へ戻す */
    private static void reopenForReapproval(DailyApplication app) {
        if (app.getStatus() == ApplicationStatus.APPROVED) {
            app.setStatus(ApplicationStatus.SUBMITTED);
        }
    }

    private void addMonthAttributes(Model model, YearMonth ym) {
        model.addAttribute("yearMonth", ym);
        model.addAttribute("monthValue", ym.toString());
        model.addAttribute("prevMonth", ym.minusMonths(1).toString());
        model.addAttribute("nextMonth", ym.plusMonths(1).toString());
    }

    private List<DailyRow> buildRows(User user, YearMonth ym) {
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();
        Map<LocalDate, DailyApplication> existing = repo
                .findByUserAndWorkDateBetweenOrderByWorkDateAsc(user, start, end)
                .stream()
                .collect(Collectors.toMap(DailyApplication::getWorkDate, Function.identity()));
        List<DailyRow> rows = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            DailyApplication app = existing.get(d);
            rows.add(app != null ? DailyRow.from(app) : DailyRow.blank(d));
        }
        return rows;
    }

    @PostMapping("/daily/{date}/save")
    public String save(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       @RequestParam WorkType workType,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime) {
        User user = SecurityUtils.requireCurrentUser();
        DailyApplication app = repo.findByUserAndWorkDate(user, date).orElseGet(() -> blankApp(user, date));
        if (app.isLocked()) {
            return "redirect:/daily?month=" + YearMonth.from(date);
        }
        applyWorkType(app, workType, startTime, endTime);
        app.setStatus(ApplicationStatus.DRAFT);
        repo.save(app);
        return "redirect:/daily?month=" + YearMonth.from(date);
    }

    @PostMapping("/daily/{date}/submit")
    public String submit(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                         @RequestParam(required = false) WorkType workType,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime) {
        User user = SecurityUtils.requireCurrentUser();
        DailyApplication app = repo.findByUserAndWorkDate(user, date).orElseGet(() -> blankApp(user, date));
        if (!app.isLocked()) {
            if (workType != null) {
                applyWorkType(app, workType, startTime, endTime);
            } else if (app.getStartTime() == null && app.getWorkType() == WorkType.SHIFT_9H) {
                applyWorkType(app, WorkType.SHIFT_9H, null, null);
            }
            app.setStatus(ApplicationStatus.SUBMITTED);
            repo.save(app);
        }
        return "redirect:/daily?month=" + YearMonth.from(date);
    }

    private static DailyApplication blankApp(User user, LocalDate date) {
        DailyApplication app = new DailyApplication();
        app.setUser(user);
        app.setWorkDate(date);
        app.setWorkType(WorkType.SHIFT_9H);
        app.setStartTime(WorkType.SHIFT_9H.getDefaultStart());
        app.setEndTime(WorkType.SHIFT_9H.getDefaultEnd());
        app.setStatus(ApplicationStatus.DRAFT);
        return app;
    }

    private static void applyWorkType(DailyApplication app, WorkType workType,
                                      LocalTime startTime, LocalTime endTime) {
        app.setWorkType(workType);
        if (workType == WorkType.PUBLIC_HOLIDAY) {
            app.setStartTime(null);
            app.setEndTime(null);
            return;
        }
        LocalTime start = startTime != null ? startTime : workType.getDefaultStart();
        LocalTime end = endTime != null ? endTime : workType.getDefaultEnd();
        app.setStartTime(start);
        app.setEndTime(end);
    }

    private static YearMonth parseMonth(String month) {
        if (month == null || month.isBlank()) {
            return AppTime.yearMonthNow();
        }
        return YearMonth.parse(month);
    }
}
