package com.aipam.repository;

import com.aipam.entity.ReviewReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ReviewReportRepository extends JpaRepository<ReviewReport, Long> {

    List<ReviewReport> findAllByOrderByCreatedAtDesc();

    Optional<ReviewReport> findByWeekStartAndWeekEnd(LocalDate weekStart, LocalDate weekEnd);

    boolean existsByWeekStartAndWeekEnd(LocalDate weekStart, LocalDate weekEnd);
}
