package com.example.kintai;

import java.time.LocalDate;
import java.time.LocalTime;

/** 日次勤怠画面の1行分（未保存日も含む表示用） */
public class DailyRow {
    private final LocalDate workDate;
    private final WorkType workType;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final ApplicationStatus status;
    private final boolean persisted;

    public DailyRow(LocalDate workDate, WorkType workType, LocalTime startTime,
                    LocalTime endTime, ApplicationStatus status, boolean persisted) {
        this.workDate = workDate;
        this.workType = workType;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
        this.persisted = persisted;
    }

    public static DailyRow blank(LocalDate date) {
        return new DailyRow(
                date,
                WorkType.SHIFT_9H,
                WorkType.SHIFT_9H.getDefaultStart(),
                WorkType.SHIFT_9H.getDefaultEnd(),
                ApplicationStatus.DRAFT,
                false
        );
    }

    public static DailyRow from(DailyApplication app) {
        return new DailyRow(
                app.getWorkDate(),
                app.getWorkType(),
                app.getStartTime(),
                app.getEndTime(),
                app.getStatus(),
                true
        );
    }

    public LocalDate getWorkDate() { return workDate; }
    public WorkType getWorkType() { return workType; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public ApplicationStatus getStatus() { return status; }
    public boolean isPersisted() { return persisted; }

    public boolean isLocked() {
        return status == ApplicationStatus.SUBMITTED || status == ApplicationStatus.APPROVED;
    }

    public boolean isEditable() {
        return !isLocked();
    }

    public boolean isPublicHoliday() {
        return workType == WorkType.PUBLIC_HOLIDAY;
    }

    /** シフト変更の対象：申請中・承認済みの公休だけ、出勤に変えられる */
    public boolean isShiftChangeTarget() {
        return isLocked() && isPublicHoliday();
    }

    /** シフト変更の対象：申請中・承認済みの出勤は、別日へ変更／公休にできる */
    public boolean isLockedWork() {
        return isLocked() && !isPublicHoliday();
    }

    /** 時刻は出さず、出勤／公休だけの表示 */
    public String getWorkLabel() {
        return isPublicHoliday() ? "公休" : "出勤";
    }

    public String getStatusLabel() {
        return status.getLabel();
    }

    public String getStatusCss() {
        return switch (status) {
            case DRAFT -> "status-draft";
            case SUBMITTED -> "status-submitted";
            case APPROVED -> "status-approved";
            case REJECTED -> "status-rejected";
        };
    }
}
