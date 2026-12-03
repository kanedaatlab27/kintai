package com.example.kintai;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    @Query("select a from Attendance a join fetch a.user order by a.clockIn desc")
    List<Attendance> findAllByOrderByClockInDesc();

    Optional<Attendance> findFirstByUserAndClockOutIsNullOrderByClockInDesc(User user);

    @Query("select a from Attendance a join fetch a.user where a.user = :user order by a.clockIn desc")
    List<Attendance> findByUserOrderByClockInDesc(User user);

    Optional<Attendance> findByIdAndUserId(Long id, Long userId);

    @Query("select a from Attendance a join fetch a.user where a.clockIn >= :start and a.clockIn < :end order by a.user.displayName asc, a.clockIn asc")
    List<Attendance> findByClockInGreaterThanEqualAndClockInLessThan(LocalDateTime start, LocalDateTime end);

    @Query("select a from Attendance a join fetch a.user where a.clockOut is null and a.clockIn < :cutoff order by a.clockIn asc")
    List<Attendance> findByClockOutIsNullAndClockInBefore(LocalDateTime cutoff);
}
