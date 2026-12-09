package com.example.kintai;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DailyApplicationRepository extends JpaRepository<DailyApplication, Long> {
    Optional<DailyApplication> findByUserAndWorkDate(User user, LocalDate workDate);

    List<DailyApplication> findByUserAndWorkDateBetweenOrderByWorkDateAsc(
            User user, LocalDate start, LocalDate end);

    @Query("select d from DailyApplication d join fetch d.user where d.status = :status order by d.user.displayName asc, d.workDate desc")
    List<DailyApplication> findByStatusOrderByWorkDateDesc(ApplicationStatus status);

    @Query("""
            select d from DailyApplication d join fetch d.user
            where d.status = :status and d.user.id = :userId
            order by d.workDate desc
            """)
    List<DailyApplication> findByStatusAndUserIdOrderByWorkDateDesc(ApplicationStatus status, Long userId);

    @Query("""
            select d from DailyApplication d join fetch d.user
            where d.status = :status and d.user.id in :userIds
            order by d.user.displayName asc, d.workDate desc
            """)
    List<DailyApplication> findByStatusAndUserIdInOrderByWorkDateDesc(
            ApplicationStatus status, Collection<Long> userIds);

    long countByStatusAndUserId(ApplicationStatus status, Long userId);

    /** 申請中・承認済みの出勤予定（公休以外） */
    @Query("""
            select d from DailyApplication d join fetch d.user
            where d.workDate between :start and :end
              and d.status in :statuses
              and d.workType = :workType
            order by d.workDate asc, d.user.displayName asc
            """)
    List<DailyApplication> findScheduledBetween(
            LocalDate start,
            LocalDate end,
            Collection<ApplicationStatus> statuses,
            WorkType workType);

    @Query("""
            select d from DailyApplication d join fetch d.user
            where d.workDate = :date
              and d.status in :statuses
              and d.workType = :workType
            order by d.user.displayName asc
            """)
    List<DailyApplication> findScheduledOn(
            LocalDate date,
            Collection<ApplicationStatus> statuses,
            WorkType workType);

    long countByStatus(ApplicationStatus status);
}
