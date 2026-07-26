package com.aipam.service;

import com.aipam.entity.StockNews;
import com.aipam.repository.HoldingRepository;
import com.aipam.repository.StockNewsRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NewsService {

    private final StockNewsRepository newsRepository;
    private final HoldingRepository holdingRepository;
    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String YAHOO_SEARCH_URL =
        "https://query1.finance.yahoo.com/v1/finance/search?q=%s&newsCount=5";

    /**
     * 采集单只股票的相关新闻
     */
    public void collectNewsForHolding(String symbol) {
        String yahooSymbol = holdingRepository.findAll().stream()
            .filter(h -> h.getSymbol().equals(symbol))
            .findFirst()
            .map(h -> switch (h.getMarket()) {
                case HK -> symbol + ".HK";
                case US -> symbol;
            })
            .orElse(symbol);

        String url = String.format(YAHOO_SEARCH_URL, yahooSymbol);

        try {
            String raw = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(raw);
            JsonNode newsItems = root.path("news");

            if (newsItems.isArray()) {
                for (JsonNode item : newsItems) {
                    String title = item.path("title").asText(null);
                    String link = item.path("link").asText(null);
                    String source = item.path("publisher").asText("Yahoo Finance");
                    Long publishTime = item.path("providerPublishTime").asLong(0);

                    if (title == null || title.isBlank()) continue;

                    // 去重
                    if (link != null && newsRepository.existsBySymbolAndUrl(symbol, link)) {
                        continue;
                    }

                    LocalDate publishDate = publishTime > 0
                        ? Instant.ofEpochSecond(publishTime).atZone(ZoneId.of("Asia/Shanghai")).toLocalDate()
                        : LocalDate.now();

                    StockNews news = new StockNews();
                    news.setSymbol(symbol);
                    news.setTitle(title);
                    news.setSource(source);
                    news.setUrl(link);
                    news.setPublishDate(publishDate);
                    newsRepository.save(news);
                }
            }
            log.info("新闻采集成功: {} ({}条)", symbol, newsItems.size());
        } catch (Exception e) {
            log.warn("新闻采集失败 {}: {}", symbol, e.getMessage());
        }
    }

    /**
     * 采集全部持仓股票的新闻
     */
    public void collectAllNews() {
        log.info("开始采集新闻...");
        holdingRepository.findAll().forEach(h ->
            collectNewsForHolding(h.getSymbol()));
        log.info("新闻采集完成");
    }

    /**
     * 查询某只股票在时间范围内的新闻
     */
    public List<StockNews> getNews(String symbol, LocalDate start, LocalDate end) {
        return newsRepository.findBySymbolAndPublishDateBetweenOrderByPublishDateDesc(symbol, start, end);
    }
}
