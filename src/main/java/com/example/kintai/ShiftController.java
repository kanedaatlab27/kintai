package com.example.kintai;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
public class ShiftController {
    private static final ZoneId TOKYO = ZoneId.of("Asia/Tokyo");
    private static final Set<ApplicationStatus> SCHEDULED_STATUSES =
            EnumSet.of(ApplicationStatus.SUBMITTED, ApplicationStatus.APPROVED);

    private final DailyApplicationRepository dailyRepo;

    public ShiftController(DailyApplicationRepository dailyRepo) {
        this.dailyRepo = dailyRepo;
    }

    @GetMapping("/shifts")
    public String list(@RequestParam(required = false) String month,
                       @RequestParam(required = false)
                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       Model model) {
        YearMonth ym = parseMonth(month);
        LocalDate today = LocalDate.now(TOKYO);
        LocalDate selected = (date != null && YearMonth.from(date).equals(ym)) ? date : null;

        List<DailyApplication> monthSchedule = dailyRepo.findScheduledBetween(
                ym.atDay(1), ym.atEndOfMonth(), SCHEDULED_STATUSES, WorkType.SHIFT_9H);
        Map<LocalDate, Long> counts = monthSchedule.stream()
                .collect(Collectors.groupingBy(DailyApplication::getWorkDate, Collectors.counting()));

        model.addAttribute("yearMonth", ym);
        model.addAttribute("monthValue", ym.toString());
        model.addAttribute("prevMonth", ym.minusMonths(1).toString());
        model.addAttribute("nextMonth", ym.plusMonths(1).toString());
        model.addAttribute("today", today);
        model.addAttribute("days", buildCalendar(ym, today, selected, counts));
        model.addAttribute("selectedDate", selected);

        if (selected != null) {
            List<DailyApplication> dayWorkers = dailyRepo.findScheduledOn(
                    selected, SCHEDULED_STATUSES, WorkType.SHIFT_9H);
            model.addAttribute("dayWorkers", dayWorkers);
        }

        return "shifts";
    }

    private static List<CalendarDay> buildCalendar(YearMonth ym, LocalDate today, LocalDate selected,
                                                   Map<LocalDate, Long> counts) {
        LocalDate first = ym.atDay(1);
        LocalDate gridStart = first.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
        LocalDate last = ym.atEndOfMonth();
        LocalDate gridEnd = last.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));

        List<CalendarDay> days = new ArrayList<>();
        for (LocalDate d = gridStart; !d.isAfter(gridEnd); d = d.plusDays(1)) {
            boolean inMonth = YearMonth.from(d).equals(ym);
            int count = inMonth ? counts.getOrDefault(d, 0L).intValue() : 0;
            days.add(new CalendarDay(
                    d,
                    inMonth,
                    d.equals(today),
                    selected != null && d.equals(selected),
                    count
            ));
        }
        return days;
    }

    private static YearMonth parseMonth(String month) {
        if (month == null || month.isBlank()) {
            return YearMonth.now(TOKYO);
        }
        return YearMonth.parse(month);
    }
}
