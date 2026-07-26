package com.aipam.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "review_report")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReviewReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "week_start", nullable = false)
    private LocalDate weekStart;

    @Column(name = "week_end", nullable = false)
    private LocalDate weekEnd;

    @Column(name = "trigger_type", nullable = false, length = 10)
    private String triggerType;  // AUTO / MANUAL

    @Column(name = "missing_dates", columnDefinition = "TEXT")
    private String missingDates;  // JSON array of missing dates

    @Column(name = "ai_report", columnDefinition = "MEDIUMTEXT")
    private String aiReport;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
