package com.example.kintai;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Component
public class AutoClockOutService {
    private static final ZoneId TOKYO = ZoneId.of("Asia/Tokyo");

    private final AttendanceRepository attendanceRepo;

    public AutoClockOutService(AttendanceRepository attendanceRepo) {
        this.attendanceRepo = attendanceRepo;
    }

    /** 毎日24:00（翌日0:00）に退勤忘れを自動退勤 */
    @Scheduled(cron = "0 0 0 * * *", zone = "Asia/Tokyo")
    public void runAtMidnight() {
        closeForgotten();
    }

    /** アプリが止まっていた場合も、起動時に前日以前の退勤忘れを24:00で閉じる */
    @EventListener(ApplicationReadyEvent.class)
    public void runOnStartup() {
        closeForgotten();
    }

    public int closeForgotten() {
        LocalDate today = LocalDate.now(TOKYO);
        LocalDateTime cutoff = today.atStartOfDay();
        List<Attendance> open = attendanceRepo.findByClockOutIsNullAndClockInBefore(cutoff);
        int count = 0;
        for (Attendance a : open) {
            LocalDateTime autoOut = a.getClockIn().toLocalDate().plusDays(1).atStartOfDay();
            a.setClockOut(autoOut);
            a.setAutoClockOut(true);
            attendanceRepo.save(a);
            count++;
        }
        return count;
    }
}
