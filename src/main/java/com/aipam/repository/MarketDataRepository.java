package com.aipam.repository;

import com.aipam.entity.MarketData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MarketDataRepository extends JpaRepository<MarketData, Long> {

    Optional<MarketData> findBySymbolAndTradeDateAndDataType(
        String symbol, LocalDate tradeDate, String dataType);

    List<MarketData> findBySymbolAndTradeDateBetweenAndDataTypeOrderByTradeDateAsc(
        String symbol, LocalDate start, LocalDate end, String dataType);

    @Query("SELECT DISTINCT m.tradeDate FROM MarketData m " +
           "WHERE m.symbol = :symbol AND m.dataType = :dataType " +
           "AND m.tradeDate BETWEEN :start AND :end")
    List<LocalDate> findExistingDates(
        @Param("symbol") String symbol,
        @Param("dataType") String dataType,
        @Param("start") LocalDate start,
        @Param("end") LocalDate end);
}
