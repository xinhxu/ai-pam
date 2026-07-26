package com.aipam.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class MarketDataService {

    public void backfillHistory(String symbol, int days) {
        log.info("MarketDataService 待实现，跳过回补: symbol={}", symbol);
    }
}
