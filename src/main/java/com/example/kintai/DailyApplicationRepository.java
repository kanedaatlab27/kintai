package com.example.kintai;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DailyApplicationRepository extends JpaRepository<DailyApplication, Long> {
    Optional<DailyApplication> findByUserAndWorkDate(User user, LocalDate workDate);

    List<DailyApplication> findByUserAndWorkDateBetweenOrderByWorkDateAsc(
            User user, LocalDate start, LocalDate end);

    @Query("select d from DailyApplication d join fetch d.user where d.status = :status order by d.workDate desc")
    List<DailyApplication> findByStatusOrderByWorkDateDesc(ApplicationStatus status);

    long countByStatus(ApplicationStatus status);
}
