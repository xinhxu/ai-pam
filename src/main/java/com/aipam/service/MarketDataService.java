package com.aipam.service;

import com.aipam.dto.YahooChartResponse;
import com.aipam.entity.MarketData;
import com.aipam.repository.HoldingRepository;
import com.aipam.repository.MarketDataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class MarketDataService {

    @Value("${app.yahoo-finance.base-url}")
    private String yahooBaseUrl;

    @Value("${app.backfill-days:30}")
    private int backfillDays;

    private final MarketDataRepository marketDataRepository;
    private final HoldingRepository holdingRepository;
    private final RestTemplate restTemplate = new RestTemplate();

    // === 指数映射 ===
    private static final String INDEX_HSI = "^HSI";      // 恒生指数
    private static final String INDEX_GSPC = "^GSPC";    // 标普500

    /**
     * 将内部股票代码转换为 Yahoo Finance 符号格式
     */
    public String toYahooSymbol(String symbol) {
        if (symbol.startsWith("^")) return symbol;  // 指数
        if (symbol.matches(".*\\.(HK|SS|SZ)$")) return symbol;  // 已有后缀
        // 判断是港股还是美股：通过 Holding 表查询
        return holdingRepository.findAll().stream()
            .filter(h -> h.getSymbol().equals(symbol))
            .findFirst()
            .map(h -> switch (h.getMarket()) {
                case HK -> symbol + ".HK";
                case US -> symbol;
            })
            .orElse(symbol);  // 默认不加后缀
    }

    /**
     * 拉取单只股票/指数的单日行情并存储
     */
    public void fetchAndSaveMarketData(String symbol, String name) {
        String yahooSymbol = toYahooSymbol(symbol);
        String url = yahooBaseUrl + "/chart/" + yahooSymbol + "?range=1d&interval=1d";

        try {
            YahooChartResponse response = restTemplate.getForObject(url, YahooChartResponse.class);
            if (response == null || response.getChart() == null || response.getChart().getResult() == null) {
                log.warn("Yahoo Finance 返回空数据: {}", yahooSymbol);
                return;
            }

            for (YahooChartResponse.Result result : response.getChart().getResult()) {
                List<Long> timestamps = result.getTimestamp();
                YahooChartResponse.Quote quote = result.getIndicators().getQuote().get(0);

                List<Double> closes = quote.getClose();
                List<Long> volumes = quote.getVolume();

                if (timestamps == null || closes == null) continue;

                for (int i = 0; i < timestamps.size(); i++) {
                    if (closes.get(i) == null) continue;

                    LocalDate tradeDate = Instant.ofEpochSecond(timestamps.get(i))
                        .atZone(ZoneId.of("Asia/Shanghai")).toLocalDate();
                    BigDecimal closePrice = BigDecimal.valueOf(closes.get(i)).setScale(4, RoundingMode.HALF_UP);
                    Long volume = volumes != null && i < volumes.size() ? volumes.get(i) : null;

                    // 计算涨跌幅
                    BigDecimal changePercent = null;
                    if (result.getMeta().getPreviousClose() != null && result.getMeta().getPreviousClose() > 0) {
                        changePercent = closePrice
                            .subtract(BigDecimal.valueOf(result.getMeta().getPreviousClose()))
                            .divide(BigDecimal.valueOf(result.getMeta().getPreviousClose()), 6, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(100))
                            .setScale(2, RoundingMode.HALF_UP);
                    }

                    String dataType = symbol.startsWith("^") ? "INDEX" : "STOCK";

                    // upsert
                    Optional<MarketData> existing = marketDataRepository
                        .findBySymbolAndTradeDateAndDataType(symbol, tradeDate, dataType);
                    MarketData md = existing.orElseGet(MarketData::new);
                    md.setSymbol(symbol);
                    md.setName(name);
                    md.setDataType(dataType);
                    md.setTradeDate(tradeDate);
                    md.setClosePrice(closePrice);
                    md.setChangePercent(changePercent);
                    md.setVolume(volume);

                    marketDataRepository.save(md);
                }
            }
            log.info("行情采集成功: {} ({})", symbol, yahooSymbol);
        } catch (Exception e) {
            log.error("行情采集失败 {}: {}", symbol, e.getMessage());
        }
    }

    /**
     * 拉取指数数据
     */
    public void fetchAndSaveIndexData(String symbol, String name) {
        fetchAndSaveMarketData(symbol, name);
    }

    /**
     * 回补历史行情
     */
    public void backfillHistory(String symbol, int days) {
        String yahooSymbol = toYahooSymbol(symbol);
        long endTime = System.currentTimeMillis() / 1000;
        long startTime = endTime - (long) days * 24 * 3600;

        String url = yahooBaseUrl + "/chart/" + yahooSymbol
            + "?period1=" + startTime + "&period2=" + endTime + "&interval=1d";

        try {
            YahooChartResponse response = restTemplate.getForObject(url, YahooChartResponse.class);
            if (response == null || response.getChart() == null || response.getChart().getResult() == null) {
                log.warn("回补历史数据为空: {}", yahooSymbol);
                return;
            }

            for (YahooChartResponse.Result result : response.getChart().getResult()) {
                List<Long> timestamps = result.getTimestamp();
                YahooChartResponse.Quote quote = result.getIndicators().getQuote().get(0);
                List<Double> closes = quote.getClose();
                List<Double> opens = quote.getOpen();
                List<Long> volumes = quote.getVolume();

                if (timestamps == null || closes == null) continue;

                Double prevClose = null;
                for (int i = 0; i < timestamps.size(); i++) {
                    if (closes.get(i) == null) continue;

                    LocalDate tradeDate = Instant.ofEpochSecond(timestamps.get(i))
                        .atZone(ZoneId.of("Asia/Shanghai")).toLocalDate();
                    BigDecimal closePrice = BigDecimal.valueOf(closes.get(i)).setScale(4, RoundingMode.HALF_UP);
                    Long volume = volumes != null && i < volumes.size() ? volumes.get(i) : null;

                    BigDecimal changePercent = null;
                    if (prevClose != null && prevClose > 0) {
                        changePercent = closePrice
                            .subtract(BigDecimal.valueOf(prevClose))
                            .divide(BigDecimal.valueOf(prevClose), 6, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(100))
                            .setScale(2, RoundingMode.HALF_UP);
                    }
                    prevClose = closes.get(i).doubleValue();

                    String dataType = symbol.startsWith("^") ? "INDEX" : "STOCK";

                    Optional<MarketData> existing = marketDataRepository
                        .findBySymbolAndTradeDateAndDataType(symbol, tradeDate, dataType);
                    if (existing.isPresent()) continue;  // 已有数据跳过

                    MarketData md = new MarketData();
                    md.setSymbol(symbol);
                    md.setName(symbol);
                    md.setDataType(dataType);
                    md.setTradeDate(tradeDate);
                    md.setClosePrice(closePrice);
                    md.setChangePercent(changePercent);
                    md.setVolume(volume);
                    marketDataRepository.save(md);
                }
            }
            log.info("回补历史数据成功: {} ({}天)", symbol, days);
        } catch (Exception e) {
            log.error("回补历史数据失败 {}: {}", symbol, e.getMessage());
        }
    }

    /**
     * 采集所有持仓股票的当日行情 + 指数数据
     */
    public void collectAllHoldingsData() {
        log.info("开始采集持仓行情...");
        holdingRepository.findAll().forEach(h ->
            fetchAndSaveMarketData(h.getSymbol(), h.getName()));

        log.info("开始采集指数数据...");
        fetchAndSaveIndexData(INDEX_HSI, "恒生指数");
        fetchAndSaveIndexData(INDEX_GSPC, "标普500");
        log.info("行情采集完成");
    }
}
