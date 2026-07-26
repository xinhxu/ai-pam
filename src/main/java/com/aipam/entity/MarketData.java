package com.aipam.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "market_data", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"symbol", "trade_date", "data_type"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MarketData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String symbol;

    @Column(length = 100)
    private String name;

    @Column(name = "data_type", nullable = false, length = 10)
    private String dataType;  // STOCK / INDEX

    @Column(name = "trade_date", nullable = false)
    private LocalDate tradeDate;

    @Column(name = "close_price", precision = 18, scale = 4)
    private BigDecimal closePrice;

    @Column(name = "change_percent", precision = 10, scale = 4)
    private BigDecimal changePercent;

    @Column(name = "volume")
    private Long volume;

    @Column(name = "collected_at")
    private LocalDateTime collectedAt;

    @PrePersist
    void onCreate() {
        this.collectedAt = LocalDateTime.now();
    }
}
