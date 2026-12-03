package com.example.kintai;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class Attendance {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private LocalDateTime clockIn;
    private LocalDateTime clockOut;

    private Double clockInLat;
    private Double clockInLng;
    private Double clockOutLat;
    private Double clockOutLng;

    private boolean autoClockOut = false;

    private boolean earlyLeave = false;

    public Long getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public LocalDateTime getClockIn() { return clockIn; }
    public void setClockIn(LocalDateTime clockIn) { this.clockIn = clockIn; }
    public LocalDateTime getClockOut() { return clockOut; }
    public void setClockOut(LocalDateTime clockOut) { this.clockOut = clockOut; }
    public Double getClockInLat() { return clockInLat; }
    public void setClockInLat(Double clockInLat) { this.clockInLat = clockInLat; }
    public Double getClockInLng() { return clockInLng; }
    public void setClockInLng(Double clockInLng) { this.clockInLng = clockInLng; }
    public Double getClockOutLat() { return clockOutLat; }
    public void setClockOutLat(Double clockOutLat) { this.clockOutLat = clockOutLat; }
    public Double getClockOutLng() { return clockOutLng; }
    public void setClockOutLng(Double clockOutLng) { this.clockOutLng = clockOutLng; }
    public boolean isAutoClockOut() { return autoClockOut; }
    public void setAutoClockOut(boolean autoClockOut) { this.autoClockOut = autoClockOut; }
    public boolean isEarlyLeave() { return earlyLeave; }
    public void setEarlyLeave(boolean earlyLeave) { this.earlyLeave = earlyLeave; }

    public boolean hasClockInLocation() {
        return clockInLat != null && clockInLng != null;
    }

    public boolean hasClockOutLocation() {
        return clockOutLat != null && clockOutLng != null;
    }
}
