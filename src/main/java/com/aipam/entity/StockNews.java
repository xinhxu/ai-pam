package com.aipam.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "stock_news")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StockNews {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String symbol;

    @Column(nullable = false, length = 500)
    private String title;

    @Column(length = 100)
    private String source;

    @Column(length = 500)
    private String url;

    @Column(name = "publish_date")
    private LocalDate publishDate;

    @Column(name = "collected_at")
    private LocalDateTime collectedAt;

    @PrePersist
    void onCreate() {
        this.collectedAt = LocalDateTime.now();
    }
}
