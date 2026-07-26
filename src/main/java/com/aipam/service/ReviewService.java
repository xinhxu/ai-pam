package com.aipam.service;

import com.aipam.dto.ClaudeMessageRequest;
import com.aipam.entity.*;
import com.aipam.repository.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewService {

    @Value("${app.claude.api-key}")
    private String claudeApiKey;

    @Value("${app.claude.model}")
    private String model;

    @Value("${app.claude.max-tokens:4096}")
    private int maxTokens;

    private final ReviewReportRepository reviewReportRepository;
    private final HoldingRepository holdingRepository;
    private final MarketDataRepository marketDataRepository;
    private final StockNewsRepository newsRepository;
    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String CLAUDE_API_URL = "https://api.anthropic.com/v1/messages";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * 生成周复盘报告
     */
    public ReviewReport generateWeeklyReview(String triggerType) {
        // 1. 确定本周范围（周一 ~ 周五）
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY));
        // 如果 weekEnd > today，则取 today
        if (weekEnd.isAfter(today)) weekEnd = today;

        // 2. 检查本周是否已有报告（去重）
        if (reviewReportRepository.existsByWeekStartAndWeekEnd(weekStart, weekEnd)) {
            log.info("本周复盘报告已存在: {} ~ {}", weekStart, weekEnd);
            return reviewReportRepository.findByWeekStartAndWeekEnd(weekStart, weekEnd).orElse(null);
        }

        // 3. 聚合数据
        String portfolioSummary = buildPortfolioSummary();
        String marketSummary = buildMarketSummary(weekStart, weekEnd);
        String newsSummary = buildNewsSummary(weekStart, weekEnd);
        List<String> missingDates = checkDataCompleteness(weekStart, weekEnd);

        // 4. 构建 Prompt
        String prompt = buildReviewPrompt(portfolioSummary, marketSummary, newsSummary, missingDates);

        // 5. 调用 Claude API
        String aiResponse = callClaudeApi(prompt);

        // 6. 保存报告
        ReviewReport report = new ReviewReport();
        report.setWeekStart(weekStart);
        report.setWeekEnd(weekEnd);
        report.setTriggerType(triggerType);
        try {
            report.setMissingDates(objectMapper.writeValueAsString(missingDates));
        } catch (JsonProcessingException e) {
            report.setMissingDates("[]");
        }
        report.setAiReport(aiResponse);
        ReviewReport saved = reviewReportRepository.save(report);

        log.info("复盘报告生成完成: {} ~ {}", weekStart, weekEnd);
        return saved;
    }

    /**
     * 获取最新报告
     */
    public ReviewReport getLatestReport() {
        List<ReviewReport> reports = reviewReportRepository.findAllByOrderByCreatedAtDesc();
        return reports.isEmpty() ? null : reports.get(0);
    }

    /**
     * 获取所有历史报告
     */
    public List<ReviewReport> getAllReports() {
        return reviewReportRepository.findAllByOrderByCreatedAtDesc();
    }

    /**
     * 获取单篇报告
     */
    public ReviewReport getReport(Long id) {
        return reviewReportRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("报告不存在: " + id));
    }

    // ----- 内部方法 -----

    private String buildPortfolioSummary() {
        List<Holding> holdings = holdingRepository.findAll();
        if (holdings.isEmpty()) return "当前无持仓";

        StringBuilder sb = new StringBuilder();
        for (Holding h : holdings) {
            sb.append(String.format("- %s (%s), %s市场, 持有%s股, 成本价%.4f, 买入日%s\n",
                h.getName(), h.getSymbol(), h.getMarket(), h.getQuantity(),
                h.getCostPrice(), h.getBuyDate().format(DATE_FMT)));
        }
        return sb.toString();
    }

    private String buildMarketSummary(LocalDate start, LocalDate end) {
        List<Holding> holdings = holdingRepository.findAll();
        StringBuilder sb = new StringBuilder();

        for (Holding h : holdings) {
            List<MarketData> data = marketDataRepository
                .findBySymbolAndTradeDateBetweenAndDataTypeOrderByTradeDateAsc(
                    h.getSymbol(), start, end, "STOCK");

            if (data.isEmpty()) {
                sb.append(String.format("%s: 本周无数据\n", h.getSymbol()));
                continue;
            }

            MarketData latest = data.get(data.size() - 1);
            MarketData first = data.get(0);
            BigDecimal weekReturn = BigDecimal.ZERO;
            if (first.getClosePrice() != null && first.getClosePrice().compareTo(BigDecimal.ZERO) > 0) {
                weekReturn = latest.getClosePrice()
                    .subtract(first.getClosePrice())
                    .divide(first.getClosePrice(), 6, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP);
            }

            sb.append(String.format("%s (%s): 本周 %.4f → %.4f, 周涨跌 %s%%, 最新一天涨跌 %s%%\n",
                h.getName(), h.getSymbol(),
                first.getClosePrice(), latest.getClosePrice(),
                weekReturn,
                latest.getChangePercent() != null ? latest.getChangePercent() : "N/A"));
        }

        // 加入指数
        appendIndexData("^HSI", "恒生指数", start, end, sb);
        appendIndexData("^GSPC", "标普500", start, end, sb);

        return sb.toString();
    }

    private void appendIndexData(String symbol, String name, LocalDate start, LocalDate end, StringBuilder sb) {
        List<MarketData> data = marketDataRepository
            .findBySymbolAndTradeDateBetweenAndDataTypeOrderByTradeDateAsc(symbol, start, end, "INDEX");
        if (!data.isEmpty()) {
            MarketData latest = data.get(data.size() - 1);
            MarketData first = data.get(0);
            BigDecimal weekReturn = BigDecimal.ZERO;
            if (first.getClosePrice() != null && first.getClosePrice().compareTo(BigDecimal.ZERO) > 0) {
                weekReturn = latest.getClosePrice()
                    .subtract(first.getClosePrice())
                    .divide(first.getClosePrice(), 6, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP);
            }
            sb.append(String.format("%s: 本周 %.2f → %.2f, 周涨跌 %s%%\n",
                name, first.getClosePrice(), latest.getClosePrice(), weekReturn));
        }
    }

    private String buildNewsSummary(LocalDate start, LocalDate end) {
        List<Holding> holdings = holdingRepository.findAll();
        StringBuilder sb = new StringBuilder();
        for (Holding h : holdings) {
            List<StockNews> newsList = newsRepository
                .findBySymbolAndPublishDateBetweenOrderByPublishDateDesc(h.getSymbol(), start, end);
            if (newsList.isEmpty()) continue;
            sb.append(String.format("\n【%s 相关新闻】\n", h.getSymbol()));
            for (StockNews n : newsList) {
                sb.append(String.format("- [%s] %s (%s)\n",
                    n.getPublishDate().format(DATE_FMT), n.getTitle(),
                    n.getSource() != null ? n.getSource() : ""));
            }
        }
        return sb.length() > 0 ? sb.toString() : "本周无相关新闻";
    }

    private List<String> checkDataCompleteness(LocalDate start, LocalDate end) {
        List<String> missing = new ArrayList<>();
        List<Holding> holdings = holdingRepository.findAll();
        for (Holding h : holdings) {
            List<LocalDate> existingDates = marketDataRepository
                .findExistingDates(h.getSymbol(), "STOCK", start, end);
            LocalDate d = start;
            while (!d.isAfter(end)) {
                if (d.getDayOfWeek().getValue() <= 5 && !existingDates.contains(d)) {
                    missing.add(String.format("%s: %s", h.getSymbol(), d.format(DATE_FMT)));
                }
                d = d.plusDays(1);
            }
        }
        return missing;
    }

    private String buildReviewPrompt(String portfolio, String market, String news,
                                      List<String> missingDates) {
        return """
你是一位专业的股票投资分析师。请根据以下信息，为我的持仓做一份周复盘报告。

## 当前持仓
%s

## 本周行情（周一到周五）
%s

## 相关新闻
%s

## 数据完整性
%s

请按以下结构输出报告：
### 一、本周收益总览
- 每只股票的盈亏情况
- 组合总体的表现

### 二、个股分析
- 每只股票本周走势分析
- 涨跌原因推测（结合新闻）

### 三、市场趋势判断
- 结合恒生指数和标普500的走势
- 港股和美股当前市场环境

### 四、风险提醒
- 需要关注的负面信号
- 潜在风险事件

### 五、操作建议
- 哪些可以继续持有
- 哪些建议减仓/加仓
- 下周关注要点
"""
            .formatted(portfolio, market, news,
                missingDates.isEmpty() ? "本周数据完整" : "缺失数据: " + String.join(", ", missingDates));
    }

    private String callClaudeApi(String prompt) {
        ClaudeMessageRequest request = ClaudeMessageRequest.builder()
            .model(model)
            .maxTokens(maxTokens)
            .messages(List.of(
                ClaudeMessageRequest.Message.builder()
                    .role("user")
                    .content(prompt)
                    .build()
            ))
            .build();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-api-key", claudeApiKey);
        headers.set("anthropic-version", "2023-06-01");

        HttpEntity<ClaudeMessageRequest> entity = new HttpEntity<>(request, headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                CLAUDE_API_URL, HttpMethod.POST, entity, String.class);

            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode content = root.path("content");
            if (content.isArray() && content.size() > 0) {
                return content.get(0).path("text").asText("AI 未返回内容");
            }
            return "AI 返回为空";
        } catch (Exception e) {
            log.error("Claude API 调用失败", e);
            return "AI 复盘生成失败: " + e.getMessage();
        }
    }
}
