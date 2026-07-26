package com.aipam.scheduler;

import com.aipam.service.MarketDataService;
import com.aipam.service.NewsService;
import com.aipam.service.ReviewService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataCollectionScheduler {

    private final MarketDataService marketDataService;
    private final NewsService newsService;
    private final ReviewService reviewService;

    /**
     * 港股收盘后采集 — 周一至周五 16:30 CST
     */
    @Scheduled(cron = "0 30 16 * * 1-5", zone = "Asia/Shanghai")
    public void collectHKData() {
        log.info("=== 定时任务：采集港股数据 ===");
        try {
            marketDataService.collectAllHoldingsData();
            newsService.collectAllNews();
            log.info("港股数据采集完成");
        } catch (Exception e) {
            log.error("港股数据采集异常", e);
        }
    }

    /**
     * 美股收盘后采集 — 周二至周六 04:30 CST（对应美东周一至周五收盘）
     */
    @Scheduled(cron = "0 30 4 * * 2-6", zone = "Asia/Shanghai")
    public void collectUSData() {
        log.info("=== 定时任务：采集美股数据 ===");
        try {
            marketDataService.collectAllHoldingsData();
            newsService.collectAllNews();
            log.info("美股数据采集完成");
        } catch (Exception e) {
            log.error("美股数据采集异常", e);
        }
    }

    /**
     * 周五复盘 — 周五 17:30 CST
     */
    @Scheduled(cron = "0 30 17 * * 5", zone = "Asia/Shanghai")
    public void weeklyReview() {
        log.info("=== 定时任务：周五 AI 复盘 ===");
        try {
            reviewService.generateWeeklyReview("AUTO");
            log.info("周五 AI 复盘完成");
        } catch (Exception e) {
            log.error("周五 AI 复盘异常", e);
        }
    }
}
