package com.aipam.repository;

import com.aipam.entity.StockNews;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface StockNewsRepository extends JpaRepository<StockNews, Long> {

    List<StockNews> findBySymbolAndPublishDateBetweenOrderByPublishDateDesc(
        String symbol, LocalDate start, LocalDate end);

    boolean existsBySymbolAndUrl(String symbol, String url);
}
