package com.aipam.repository;

import com.aipam.entity.Holding;
import com.aipam.entity.Market;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HoldingRepository extends JpaRepository<Holding, Long> {
    List<Holding> findByMarket(Market market);
    boolean existsBySymbol(String symbol);
}
