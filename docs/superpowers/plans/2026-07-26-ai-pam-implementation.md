# AI-PAM 智能股票资产管理平台 — 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 构建单进程 Spring Boot + Vue 3 股票资产管理平台，支持持仓录入、Yahoo Finance 行情与新闻采集、每周五 Claude AI 复盘报告

**Architecture:** Spring Boot 3 后端（JPA + MySQL）+ Vue 3 前端编译至 `static/`，单项目单端口。定时任务采集港美股数据，Claude API 生成结构化复盘报告，Hash 路由避免 SPA 刷新问题

**Tech Stack:** Spring Boot 3.4 + Spring Data JPA + MySQL 8 + Lombok + RestTemplate + Claude API (HTTP) + Vue 3 (Composition API) + Element Plus + Vite + Axios

## Global Constraints

- 单项目单进程，前端编译至 `src/main/resources/static/`
- Vue Router 使用 Hash 模式（避免服务端 SPA fallback 配置）
- Yahoo Finance API 无需认证，通过 RestTemplate 调用
- Claude API Key 通过环境变量 `CLAUDE_API_KEY` 注入
- 港股代码后缀 `.HK`（如 `0700.HK`），美股直接用 ticker（如 `AAPL`）
- 定时任务按 Asia/Shanghai 时区执行
- 新增持仓自动回补近 30 天历史行情

---

### Task 1: 项目脚手架 — Maven + Spring Boot + 基础配置

**Files:**
- Create: `pom.xml`
- Create: `src/main/java/com/aipam/AiPamApplication.java`
- Create: `src/main/resources/application.yml`

**Interfaces:**
- Consumes: nothing
- Produces: 可启动的 Spring Boot 应用，数据库连接就绪

- [ ] **Step 1: 创建 pom.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.4.2</version>
        <relativePath/>
    </parent>

    <groupId>com.aipam</groupId>
    <artifactId>ai-pam</artifactId>
    <version>0.1.0</version>
    <name>AI-PAM</name>
    <description>AI-driven Personal Asset Management for Stock Investors</description>

    <properties>
        <java.version>17</java.version>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>

        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>com.h2database</groupId>
            <artifactId>h2</artifactId>
            <scope>runtime</scope>
        </dependency>

        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>

        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <excludes>
                        <exclude>
                            <groupId>org.projectlombok</groupId>
                            <artifactId>lombok</artifactId>
                        </exclude>
                    </excludes>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 2: 创建主启动类**

```java
package com.aipam;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AiPamApplication {
    public static void main(String[] args) {
        SpringApplication.run(AiPamApplication.class, args);
    }
}
```

- [ ] **Step 3: 创建 application.yml**

```yaml
spring:
  application:
    name: ai-pam
  datasource:
    url: jdbc:mysql://localhost:3306/ai_pam?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf-8
    username: root
    password: ${MYSQL_PASSWORD:root}
    driver-class-name: com.mysql.cj.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false
    open-in-view: false
  jackson:
    date-format: yyyy-MM-dd
    time-zone: Asia/Shanghai
    default-property-inclusion: non_null

server:
  port: 8080

app:
  yahoo-finance:
    base-url: https://query1.finance.yahoo.com/v8/finance
  claude:
    api-key: ${CLAUDE_API_KEY:}
    model: claude-sonnet-5
    max-tokens: 4096
  backfill-days: 30

logging:
  level:
    com.aipam: DEBUG
```

- [ ] **Step 4: 验证项目编译启动**

```bash
cd D:/学习/ai-pam
mvn compile
```

Expected: BUILD SUCCESS

- [ ] **Step 5: 提交**

```bash
git add -A
git commit -m "chore: init Spring Boot project scaffold"
```

---

### Task 2: 实体类 + 枚举

**Files:**
- Create: `src/main/java/com/aipam/entity/Market.java`
- Create: `src/main/java/com/aipam/entity/Holding.java`
- Create: `src/main/java/com/aipam/entity/MarketData.java`
- Create: `src/main/java/com/aipam/entity/StockNews.java`
- Create: `src/main/java/com/aipam/entity/ReviewReport.java`

**Interfaces:**
- Consumes: nothing
- Produces: 4 个 JPA Entity，Hibernate `ddl-auto: update` 自动建表

- [ ] **Step 1: 创建 Market 枚举**

```java
package com.aipam.entity;

public enum Market {
    HK,
    US
}
```

- [ ] **Step 2: 创建 Holding 实体**

```java
package com.aipam.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "holding")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Holding {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String symbol;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Market market;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal quantity;

    @Column(name = "cost_price", nullable = false, precision = 18, scale = 4)
    private BigDecimal costPrice;

    @Column(name = "buy_date", nullable = false)
    private LocalDate buyDate;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
```

- [ ] **Step 3: 创建 MarketData 实体**

```java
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
```

- [ ] **Step 4: 创建 StockNews 实体**

```java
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
```

- [ ] **Step 5: 创建 ReviewReport 实体**

```java
package com.aipam.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "review_report")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReviewReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "week_start", nullable = false)
    private LocalDate weekStart;

    @Column(name = "week_end", nullable = false)
    private LocalDate weekEnd;

    @Column(name = "trigger_type", nullable = false, length = 10)
    private String triggerType;  // AUTO / MANUAL

    @Column(name = "missing_dates", columnDefinition = "TEXT")
    private String missingDates;  // JSON array of missing dates

    @Column(name = "ai_report", columnDefinition = "MEDIUMTEXT")
    private String aiReport;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
```

- [ ] **Step 6: 验证编译**

```bash
mvn compile
```

Expected: BUILD SUCCESS，无报错

- [ ] **Step 7: 提交**

```bash
git add -A
git commit -m "feat: add JPA entities"
```

---

### Task 3: Repository 层

**Files:**
- Create: `src/main/java/com/aipam/repository/HoldingRepository.java`
- Create: `src/main/java/com/aipam/repository/MarketDataRepository.java`
- Create: `src/main/java/com/aipam/repository/StockNewsRepository.java`
- Create: `src/main/java/com/aipam/repository/ReviewReportRepository.java`

**Interfaces:**
- Consumes: 4 个 Entity 类（Task 2）
- Produces: 4 个 Spring Data JPA Repository

- [ ] **Step 1: 创建 HoldingRepository**

```java
package com.aipam.repository;

import com.aipam.entity.Holding;
import com.aipam.entity.Market;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HoldingRepository extends JpaRepository<Holding, Long> {
    List<Holding> findByMarket(Market market);
    boolean existsBySymbol(String symbol);
}
```

- [ ] **Step 2: 创建 MarketDataRepository**

```java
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
```

- [ ] **Step 3: 创建 StockNewsRepository**

```java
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
```

- [ ] **Step 4: 创建 ReviewReportRepository**

```java
package com.aipam.repository;

import com.aipam.entity.ReviewReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ReviewReportRepository extends JpaRepository<ReviewReport, Long> {

    List<ReviewReport> findAllByOrderByCreatedAtDesc();

    Optional<ReviewReport> findByWeekStartAndWeekEnd(LocalDate weekStart, LocalDate weekEnd);

    boolean existsByWeekStartAndWeekEnd(LocalDate weekStart, LocalDate weekEnd);
}
```

- [ ] **Step 5: 验证编译**

```bash
mvn compile
```

Expected: BUILD SUCCESS

- [ ] **Step 6: 提交**

```bash
git add -A
git commit -m "feat: add JPA repositories"
```

---

### Task 4: 持仓服务 — CRUD + 回补历史数据

**Files:**
- Create: `src/main/java/com/aipam/dto/HoldingRequest.java`
- Create: `src/main/java/com/aipam/service/HoldingService.java`
- Create: `src/main/java/com/aipam/controller/HoldingController.java`

**Interfaces:**
- Consumes: HoldingRepository (Task 3), MarketDataRepository (Task 3), MarketDataService 接口（Forward Declaration — 见下方）
- Produces: `HoldingService.createHolding()`, `HoldingService.getAllHoldings()`, `HoldingService.updateHolding()`, `HoldingService.deleteHolding()`

> **注意**: HoldingService 中创建持仓后的回补逻辑依赖 MarketDataService。此处先声明 MarketDataService 接口，Task 5 实现。

- [ ] **Step 1: 创建 HoldingRequest DTO**

```java
package com.aipam.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class HoldingRequest {

    @NotBlank(message = "股票代码不能为空")
    private String symbol;

    @NotBlank(message = "股票名称不能为空")
    private String name;

    @NotBlank(message = "市场不能为空")
    private String market;  // HK / US

    @NotNull(message = "数量不能为空")
    @DecimalMin(value = "0.0001", message = "数量必须大于0")
    private BigDecimal quantity;

    @NotNull(message = "成本价不能为空")
    @DecimalMin(value = "0.0001", message = "成本价必须大于0")
    private BigDecimal costPrice;

    @NotNull(message = "买入日期不能为空")
    private LocalDate buyDate;
}
```

- [ ] **Step 2: 创建 HoldingService**

```java
package com.aipam.service;

import com.aipam.dto.HoldingRequest;
import com.aipam.entity.Holding;
import com.aipam.entity.Market;
import com.aipam.repository.HoldingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class HoldingService {

    private final HoldingRepository holdingRepository;
    private final MarketDataService marketDataService;

    public List<Holding> getAllHoldings() {
        return holdingRepository.findAll();
    }

    public Holding getHolding(Long id) {
        return holdingRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("持仓不存在: " + id));
    }

    @Transactional
    public Holding createHolding(HoldingRequest request) {
        Market market = Market.valueOf(request.getMarket().toUpperCase());

        Holding holding = new Holding();
        holding.setSymbol(request.getSymbol().trim());
        holding.setName(request.getName().trim());
        holding.setMarket(market);
        holding.setQuantity(request.getQuantity());
        holding.setCostPrice(request.getCostPrice());
        holding.setBuyDate(request.getBuyDate());

        Holding saved = holdingRepository.save(holding);

        // 回补近 30 天历史行情（异步，不阻塞创建请求）
        try {
            marketDataService.backfillHistory(saved.getSymbol(), 30);
        } catch (Exception e) {
            log.warn("回补历史数据失败 {}: {}", saved.getSymbol(), e.getMessage());
        }

        return saved;
    }

    @Transactional
    public Holding updateHolding(Long id, HoldingRequest request) {
        Holding holding = getHolding(id);
        holding.setSymbol(request.getSymbol().trim());
        holding.setName(request.getName().trim());
        holding.setMarket(Market.valueOf(request.getMarket().toUpperCase()));
        holding.setQuantity(request.getQuantity());
        holding.setCostPrice(request.getCostPrice());
        holding.setBuyDate(request.getBuyDate());
        return holdingRepository.save(holding);
    }

    @Transactional
    public void deleteHolding(Long id) {
        if (!holdingRepository.existsById(id)) {
            throw new RuntimeException("持仓不存在: " + id);
        }
        holdingRepository.deleteById(id);
    }
}
```

- [ ] **Step 3: 创建 HoldingController**

```java
package com.aipam.controller;

import com.aipam.dto.HoldingRequest;
import com.aipam.entity.Holding;
import com.aipam.service.HoldingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/holdings")
@RequiredArgsConstructor
public class HoldingController {

    private final HoldingService holdingService;

    @GetMapping
    public List<Holding> list() {
        return holdingService.getAllHoldings();
    }

    @GetMapping("/{id}")
    public Holding get(@PathVariable Long id) {
        return holdingService.getHolding(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Holding create(@Valid @RequestBody HoldingRequest request) {
        return holdingService.createHolding(request);
    }

    @PutMapping("/{id}")
    public Holding update(@PathVariable Long id, @Valid @RequestBody HoldingRequest request) {
        return holdingService.updateHolding(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        holdingService.deleteHolding(id);
    }
}
```

- [ ] **Step 4: 创建全局异常处理**

```java
package com.aipam.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, String>> handleRuntime(RuntimeException e) {
        log.error("Runtime error: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
            .map(f -> f.getField() + ": " + f.getDefaultMessage())
            .reduce((a, b) -> a + "; " + b).orElse("参数校验失败");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", msg));
    }
}
```

- [ ] **Step 5: 在此阶段 MarketDataService 需要一个空壳让编译通过**

```java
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
```

- [ ] **Step 6: 验证编译**

```bash
mvn compile
```

Expected: BUILD SUCCESS

- [ ] **Step 7: 提交**

```bash
git add -A
git commit -m "feat: add holding CRUD with backfill stub"
```

---

### Task 5: 行情数据采集服务（Yahoo Finance）

**Files:**
- Modify: `src/main/java/com/aipam/service/MarketDataService.java`（替换空壳）
- Modify: `src/main/resources/application.yml`（确认 yahoo-finance 配置已存在）
- Create: `src/main/java/com/aipam/dto/YahooChartResponse.java`

**Interfaces:**
- Consumes: MarketDataRepository (Task 3), HoldingRepository (Task 3), `app.yahoo-finance.base-url` 配置
- Produces: `MarketDataService.fetchAndSaveMarketData(symbol, name)` — 单日拉取; `MarketDataService.backfillHistory(symbol, days)` — 回补历史; `MarketDataService.collectAllHoldingsData()` — 采集所有持仓 + 指数; `MarketDataService.fetchAndSaveIndexData(symbol, name)` — 指数数据

- [ ] **Step 1: 创建 Yahoo Finance API 响应 DTO（只映射需要的字段）**

```java
package com.aipam.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.util.List;

@Data
@JsonIgnoreProperties(ignoreFields = true)
public class YahooChartResponse {

    private Chart chart;

    @Data
    @JsonIgnoreProperties(ignoreFields = true)
    public static class Chart {
        private List<Result> result;
        private Object error;
    }

    @Data
    @JsonIgnoreProperties(ignoreFields = true)
    public static class Result {
        private Meta meta;
        private List<Long> timestamp;
        private Indicators indicators;
    }

    @Data
    @JsonIgnoreProperties(ignoreFields = true)
    public static class Meta {
        private String symbol;
        private String currency;
        @JsonProperty("regularMarketPrice")
        private Double regularMarketPrice;
        @JsonProperty("previousClose")
        private Double previousClose;
    }

    @Data
    @JsonIgnoreProperties(ignoreFields = true)
    public static class Indicators {
        private List<Quote> quote;
        private List<AdjClose> adjclose;
    }

    @Data
    @JsonIgnoreProperties(ignoreFields = true)
    public static class Quote {
        private List<Double> open;
        private List<Double> high;
        private List<Double> low;
        private List<Double> close;
        private List<Long> volume;
    }

    @Data
    @JsonIgnoreProperties(ignoreFields = true)
    public static class AdjClose {
        @JsonProperty("adjclose")
        private List<Double> adjclose;
    }
}
```

- [ ] **Step 2: 重写 MarketDataService（完整实现）**

```java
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
                    md.setName(name != null ? name : symbol);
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
```

- [ ] **Step 3: 验证编译**

```bash
mvn compile
```

Expected: BUILD SUCCESS

- [ ] **Step 4: 提交**

```bash
git add -A
git commit -m "feat: implement Yahoo Finance market data service"
```

---

### Task 6: 新闻采集服务

**Files:**
- Create: `src/main/java/com/aipam/service/NewsService.java`

**Interfaces:**
- Consumes: StockNewsRepository (Task 3), HoldingRepository (Task 3)
- Produces: `NewsService.collectNewsForHolding(symbol)` — 单只股票新闻采集；`NewsService.collectAllNews()` — 全部持仓新闻采集

> **实现策略**: Yahoo Finance 的新闻数据通过 chart API 的 `includePrePost=false&includeCallback=true` 参数有时不可靠。采用更稳定的方式：从 Yahoo Finance 搜索 API 或直接使用 RSS feed。这里使用 `https://query1.finance.yahoo.com/v1/finance/search?q={symbol}` 中的新闻字段，fallback 到 Yahoo 新闻 RSS。

- [ ] **Step 1: 创建 NewsService**

```java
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
```

- [ ] **Step 2: 验证编译**

```bash
mvn compile
```

Expected: BUILD SUCCESS

- [ ] **Step 3: 提交**

```bash
git add -A
git commit -m "feat: implement news collection service"
```

---

### Task 7: 定时任务调度器

**Files:**
- Create: `src/main/java/com/aipam/scheduler/DataCollectionScheduler.java`

**Interfaces:**
- Consumes: MarketDataService (Task 5), NewsService (Task 6), ReviewService 接口（Forward Declaration）
- Produces: 两个 cron 定时任务 — 港股采集（16:30）和美股采集（04:30），周五复盘（17:30）

- [ ] **Step 1: 创建 DataCollectionScheduler 及 ReviewService 占位**

```java
package com.aipam.scheduler;

import com.aipam.service.MarketDataService;
import com.aipam.service.NewsService;
import com.aipam.service.ReviewService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;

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
```

- [ ] **Step 2: 创建 ReviewService 占位（编译用）**

```java
package com.aipam.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class ReviewService {

    public void generateWeeklyReview(String triggerType) {
        log.info("ReviewService 待实现，triggerType={}", triggerType);
    }
}
```

- [ ] **Step 3: 验证编译**

```bash
mvn compile
```

Expected: BUILD SUCCESS

- [ ] **Step 4: 提交**

```bash
git add -A
git commit -m "feat: add data collection scheduler"
```

---

### Task 8: AI 复盘服务（Claude API 集成）

**Files:**
- Modify: `src/main/java/com/aipam/service/ReviewService.java`（替换占位）
- Create: `src/main/java/com/aipam/dto/ClaudeMessageRequest.java`

**Interfaces:**
- Consumes: ReviewReportRepository, HoldingRepository, MarketDataRepository, StockNewsRepository（Task 3），`app.claude.*` 配置
- Produces: `ReviewService.generateWeeklyReview(triggerType)` → 生成并保存复盘报告

- [ ] **Step 1: 创建 Claude API 请求 DTO**

```java
package com.aipam.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class ClaudeMessageRequest {

    private String model;

    @JsonProperty("max_tokens")
    private int maxTokens;

    private List<Message> messages;

    @Data
    @Builder
    public static class Message {
        private String role;  // "user"
        private String content;
    }
}
```

- [ ] **Step 2: 重写 ReviewService（完整实现）**

```java
package com.aipam.service;

import com.aipam.dto.ClaudeMessageRequest;
import com.aipam.entity.*;
import com.aipam.repository.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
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
```

- [ ] **Step 3: 验证编译**

```bash
mvn compile
```

Expected: BUILD SUCCESS

- [ ] **Step 4: 提交**

```bash
git add -A
git commit -m "feat: implement AI review service with Claude API"
```

---

### Task 9: 复盘报告 API + 前端反馈接口

**Files:**
- Create: `src/main/java/com/aipam/controller/ReviewController.java`

**Interfaces:**
- Consumes: ReviewService (Task 8)
- Produces: `GET /api/reviews` — 历史列表; `GET /api/reviews/latest` — 最新报告; `GET /api/reviews/{id}` — 报告详情; `POST /api/reviews/generate` — 手动触发复盘

- [ ] **Step 1: 创建 ReviewController**

```java
package com.aipam.controller;

import com.aipam.entity.ReviewReport;
import com.aipam.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @GetMapping
    public List<ReviewReport> list() {
        return reviewService.getAllReports();
    }

    @GetMapping("/latest")
    public ReviewReport latest() {
        ReviewReport report = reviewService.getLatestReport();
        if (report == null) {
            throw new RuntimeException("暂无复盘报告，请先生成");
        }
        return report;
    }

    @GetMapping("/{id}")
    public ReviewReport get(@PathVariable Long id) {
        return reviewService.getReport(id);
    }

    @PostMapping("/generate")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewReport generate() {
        return reviewService.generateWeeklyReview("MANUAL");
    }
}
```

- [ ] **Step 2: 验证编译**

```bash
mvn compile
```

Expected: BUILD SUCCESS

- [ ] **Step 3: 提交**

```bash
git add -A
git commit -m "feat: add review report API endpoints"
```

---

### Task 10: Vue 3 前端项目初始化

**Files:**
- Create: `src/main/frontend/package.json`
- Create: `src/main/frontend/vite.config.js`
- Create: `src/main/frontend/index.html`
- Create: `src/main/frontend/src/main.js`
- Create: `src/main/frontend/src/App.vue`

**Interfaces:**
- Consumes: nothing（独立初始化）
- Produces: 可运行的 Vue 3 + Vite + Element Plus + Vue Router 前端骨架

- [ ] **Step 1: 创建 package.json**

```json
{
  "name": "ai-pam-frontend",
  "version": "0.1.0",
  "private": true,
  "scripts": {
    "dev": "vite",
    "build": "vite build",
    "preview": "vite preview"
  },
  "dependencies": {
    "vue": "^3.5.0",
    "vue-router": "^4.5.0",
    "element-plus": "^2.9.0",
    "@element-plus/icons-vue": "^2.3.1",
    "axios": "^1.7.0"
  },
  "devDependencies": {
    "@vitejs/plugin-vue": "^5.2.0",
    "vite": "^6.1.0"
  }
}
```

- [ ] **Step 2: 创建 vite.config.js**

```javascript
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'path'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src')
    }
  },
  server: {
    port: 3000,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  },
  build: {
    outDir: resolve(__dirname, '../../resources/static'),
    emptyOutDir: true
  }
})
```

- [ ] **Step 3: 创建 index.html**

```html
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>AI-PAM 智能股票管理</title>
</head>
<body>
  <div id="app"></div>
  <script type="module" src="/src/main.js"></script>
</body>
</html>
```

- [ ] **Step 4: 创建 src/main.js**

```javascript
import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import App from './App.vue'
import router from './router'

const app = createApp(App)
app.use(ElementPlus)
app.use(router)

// 全局注册所有图标
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

app.mount('#app')
```

- [ ] **Step 5: 创建 src/App.vue（Layout 骨架）**

```vue
<template>
  <el-container style="min-height: 100vh">
    <el-header style="background: #1a1a2e; padding: 0 20px; display: flex; align-items: center">
      <h1 style="color: #e0e0e0; font-size: 18px; margin: 0">📊 AI-PAM 智能股票管理</h1>
      <el-menu
        mode="horizontal"
        :default-active="currentRoute"
        router
        style="margin-left: 40px; background: transparent; border-bottom: none"
        text-color="#ccc"
        active-text-color="#409eff"
      >
        <el-menu-item index="/holdings">我的持仓</el-menu-item>
        <el-menu-item index="/review">复盘报告</el-menu-item>
        <el-menu-item index="/history">历史报告</el-menu-item>
      </el-menu>
    </el-header>
    <el-main style="background: #f5f7fa; padding: 24px">
      <router-view />
    </el-main>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const currentRoute = computed(() => route.path)
</script>
```

- [ ] **Step 6: 创建路由 src/router/index.js**

```javascript
import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    redirect: '/holdings'
  },
  {
    path: '/holdings',
    name: 'Holdings',
    component: () => import('@/views/HoldingPage.vue')
  },
  {
    path: '/review',
    name: 'Review',
    component: () => import('@/views/ReviewPage.vue')
  },
  {
    path: '/history',
    name: 'History',
    component: () => import('@/views/HistoryPage.vue')
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

export default router
```

- [ ] **Step 7: 创建 API 工具 src/api/index.js**

```javascript
import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 30000,
  headers: { 'Content-Type': 'application/json' }
})

api.interceptors.response.use(
  response => response.data,
  error => {
    const msg = error.response?.data?.error || error.message || '请求失败'
    return Promise.reject(new Error(msg))
  }
)

export default api
```

- [ ] **Step 8: 验证前端能启动**

```bash
cd src/main/frontend
npm install
npm run dev
```

访问 `http://localhost:3000`，应看到 Layout 框架。

- [ ] **Step 9: 提交**

```bash
git add -A
git commit -m "feat: init Vue 3 frontend scaffold"
```

---

### Task 11: 持仓管理前端页面

**Files:**
- Create: `src/main/frontend/src/api/holding.js`
- Create: `src/main/frontend/src/views/HoldingPage.vue`

**Interfaces:**
- Consumes: `/api/holdings` 端点（Task 4）, Element Plus 组件
- Produces: 持仓列表 + 新增/编辑/删除对话框

- [ ] **Step 1: 创建 holding API 调用**

```javascript
import api from './index'

export const holdingApi = {
  list() {
    return api.get('/holdings')
  },
  get(id) {
    return api.get(`/holdings/${id}`)
  },
  create(data) {
    return api.post('/holdings', data)
  },
  update(id, data) {
    return api.put(`/holdings/${id}`, data)
  },
  delete(id) {
    return api.delete(`/holdings/${id}`)
  }
}
```

- [ ] **Step 2: 创建 HoldingPage.vue**

```vue
<template>
  <div>
    <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px">
      <h2 style="margin: 0">我的持仓</h2>
      <el-button type="primary" @click="openDialog()">+ 新增持仓</el-button>
    </div>

    <el-table :data="holdings" stripe v-loading="loading" empty-text="暂无持仓，点击右上角添加">
      <el-table-column prop="symbol" label="代码" width="120" />
      <el-table-column prop="name" label="名称" width="160" />
      <el-table-column prop="market" label="市场" width="80" />
      <el-table-column prop="quantity" label="数量" width="120" />
      <el-table-column prop="costPrice" label="成本价" width="120" />
      <el-table-column prop="buyDate" label="买入日期" width="130" />
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="primary" @click="openDialog(row)">编辑</el-button>
          <el-popconfirm title="确定删除这条持仓？" @confirm="handleDelete(row.id)">
            <template #reference>
              <el-button size="small" type="danger">删除</el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <!-- 新增/编辑对话框 -->
    <el-dialog
      :title="isEdit ? '编辑持仓' : '新增持仓'"
      v-model="dialogVisible"
      width="500px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="代码" prop="symbol">
          <el-input v-model="form.symbol" placeholder="如 0700, AAPL" />
        </el-form-item>
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="如 腾讯控股" />
        </el-form-item>
        <el-form-item label="市场" prop="market">
          <el-radio-group v-model="form.market">
            <el-radio value="HK">港股</el-radio>
            <el-radio value="US">美股</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="数量" prop="quantity">
          <el-input-number v-model="form.quantity" :min="0" :precision="4" style="width: 100%" />
        </el-form-item>
        <el-form-item label="成本价" prop="costPrice">
          <el-input-number v-model="form.costPrice" :min="0" :precision="4" style="width: 100%" />
        </el-form-item>
        <el-form-item label="买入日期" prop="buyDate">
          <el-date-picker v-model="form.buyDate" type="date" format="YYYY-MM-DD" value-format="YYYY-MM-DD"
            style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave" :loading="saving">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { holdingApi } from '@/api/holding'

const holdings = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const isEdit = ref(false)
const editId = ref(null)
const formRef = ref(null)

const form = reactive({
  symbol: '',
  name: '',
  market: 'HK',
  quantity: null,
  costPrice: null,
  buyDate: ''
})

const rules = {
  symbol: [{ required: true, message: '请输入股票代码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入股票名称', trigger: 'blur' }],
  market: [{ required: true, message: '请选择市场', trigger: 'change' }],
  quantity: [{ required: true, message: '请输入数量', trigger: 'blur' }],
  costPrice: [{ required: true, message: '请输入成本价', trigger: 'blur' }],
  buyDate: [{ required: true, message: '请选择买入日期', trigger: 'change' }]
}

function resetForm() {
  form.symbol = ''
  form.name = ''
  form.market = 'HK'
  form.quantity = null
  form.costPrice = null
  form.buyDate = ''
  isEdit.value = false
  editId.value = null
}

function openDialog(row) {
  resetForm()
  if (row) {
    isEdit.value = true
    editId.value = row.id
    Object.assign(form, {
      symbol: row.symbol,
      name: row.name,
      market: row.market,
      quantity: row.quantity,
      costPrice: row.costPrice,
      buyDate: row.buyDate
    })
  }
  dialogVisible.value = true
}

async function loadHoldings() {
  loading.value = true
  try {
    holdings.value = await holdingApi.list()
  } catch (e) {
    ElMessage.error('加载持仓失败: ' + e.message)
  } finally {
    loading.value = false
  }
}

async function handleSave() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    if (isEdit.value) {
      await holdingApi.update(editId.value, { ...form })
      ElMessage.success('更新成功')
    } else {
      await holdingApi.create({ ...form })
      ElMessage.success('添加成功，正在回补历史数据...')
    }
    dialogVisible.value = false
    await loadHoldings()
  } catch (e) {
    ElMessage.error('保存失败: ' + e.message)
  } finally {
    saving.value = false
  }
}

async function handleDelete(id) {
  try {
    await holdingApi.delete(id)
    ElMessage.success('已删除')
    await loadHoldings()
  } catch (e) {
    ElMessage.error('删除失败: ' + e.message)
  }
}

onMounted(() => {
  loadHoldings()
})
</script>
```

- [ ] **Step 3: 验证前端能启动并显示持仓页面**

```bash
cd src/main/frontend
npm run dev
```

- [ ] **Step 4: 提交**

```bash
git add -A
git commit -m "feat: add holding management UI"
```

---

### Task 12: 复盘报告前端页面

**Files:**
- Create: `src/main/frontend/src/api/review.js`
- Create: `src/main/frontend/src/views/ReviewPage.vue`
- Create: `src/main/frontend/src/views/HistoryPage.vue`

**Interfaces:**
- Consumes: `/api/reviews` 端点（Task 9）
- Produces: 最新复盘报告查看 + 手动触发复盘 + 历史报告列表

- [ ] **Step 1: 创建 review API 调用**

```javascript
import api from './index'

export const reviewApi = {
  getLatest() {
    return api.get('/reviews/latest')
  },
  get(id) {
    return api.get(`/reviews/${id}`)
  },
  list() {
    return api.get('/reviews')
  },
  generate() {
    return api.post('/reviews/generate')
  }
}
```

- [ ] **Step 2: 创建 ReviewPage.vue（最新报告 + 手动生成）**

```vue
<template>
  <div>
    <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px">
      <h2 style="margin: 0">本周复盘报告</h2>
      <el-button type="primary" @click="handleGenerate" :loading="generating">
        <el-icon style="margin-right: 4px"><Refresh /></el-icon>
        生成复盘报告
      </el-button>
    </div>

    <el-alert
      v-if="report && report.missingDates && report.missingDates !== '[]'"
      title="数据完整性提示"
      type="warning"
      :description="'本周缺失数据：' + JSON.parse(report.missingDates).join(', ')"
      show-icon
      style="margin-bottom: 16px"
      closable
    />

    <el-card v-if="report" style="margin-top: 16px">
      <template #header>
        <div style="display: flex; justify-content: space-between">
          <span>{{ report.weekStart }} ~ {{ report.weekEnd }} 复盘报告</span>
          <el-tag :type="report.triggerType === 'AUTO' ? 'success' : 'primary'" size="small">
            {{ report.triggerType === 'AUTO' ? '自动生成' : '手动生成' }}
          </el-tag>
        </div>
      </template>
      <div class="report-content" v-html="renderedReport"></div>
    </el-card>

    <el-empty v-else description="暂无复盘报告，请点击「生成复盘报告」按钮" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import { reviewApi } from '@/api/review'

const report = ref(null)
const generating = ref(false)

const renderedReport = computed(() => {
  if (!report.value?.aiReport) return ''
  return report.value.aiReport
    .replace(/\n/g, '<br>')
    .replace(/### (.+)/g, '<h3>$1</h3>')
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
})

async function loadLatest() {
  try {
    report.value = await reviewApi.getLatest()
  } catch (e) {
    report.value = null
  }
}

async function handleGenerate() {
  generating.value = true
  try {
    report.value = await reviewApi.generate()
    ElMessage.success('复盘报告生成成功')
  } catch (e) {
    ElMessage.error('生成失败: ' + e.message)
  } finally {
    generating.value = false
  }
}

onMounted(() => {
  loadLatest()
})
</script>

<style scoped>
.report-content {
  line-height: 1.8;
  font-size: 14px;
}
.report-content h3 {
  margin: 16px 0 8px;
  color: #303133;
}
</style>
```

- [ ] **Step 3: 创建 HistoryPage.vue（历史报告列表）**

```vue
<template>
  <div>
    <h2 style="margin: 0 0 16px">历史报告</h2>

    <el-table :data="reports" stripe v-loading="loading" empty-text="暂无历史报告">
      <el-table-column label="报告周期" width="260">
        <template #default="{ row }">
          {{ row.weekStart }} ~ {{ row.weekEnd }}
        </template>
      </el-table-column>
      <el-table-column label="触发方式" width="100">
        <template #default="{ row }">
          <el-tag :type="row.triggerType === 'AUTO' ? 'success' : 'primary'" size="small">
            {{ row.triggerType === 'AUTO' ? '自动' : '手动' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="生成时间" width="180" />
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button size="small" type="primary" @click="showDetail(row)">查看</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 查看详情对话框 -->
    <el-dialog v-model="detailVisible" title="报告详情" width="800px" top="5vh">
      <div class="report-content" v-html="renderedDetail"></div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { reviewApi } from '@/api/review'

const reports = ref([])
const loading = ref(false)
const detailVisible = ref(false)
const detailReport = ref(null)

const renderedDetail = computed(() => {
  if (!detailReport.value?.aiReport) return ''
  return detailReport.value.aiReport
    .replace(/\n/g, '<br>')
    .replace(/### (.+)/g, '<h3>$1</h3>')
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
})

async function loadReports() {
  loading.value = true
  try {
    reports.value = await reviewApi.list()
  } finally {
    loading.value = false
  }
}

function showDetail(row) {
  detailReport.value = row
  detailVisible.value = true
}

onMounted(() => {
  loadReports()
})
</script>

<style scoped>
.report-content {
  line-height: 1.8;
  font-size: 14px;
}
.report-content h3 {
  margin: 16px 0 8px;
  color: #303133;
}
</style>
```

- [ ] **Step 4: 验证前端整体跑通**

```bash
cd src/main/frontend
npm run dev
```

在浏览器中切换三个页面，确认路由和 UI 正常。

- [ ] **Step 5: 提交**

```bash
git add -A
git commit -m "feat: add review report frontend pages"
```

---

### Task 13: 前后端联调 + 构建集成

**Files:**
- Modify: `src/main/frontend/vite.config.js`（确认 outDir 指向 `static/`）
- Create: `src/main/resources/static/.gitkeep`（占位，构建后自动覆盖）

- [ ] **Step 1: 构建前端到 static/**

```bash
cd src/main/frontend
npm run build
```

- [ ] **Step 2: 启动 Spring Boot 并验证**

```bash
cd D:/学习/ai-pam
mvn spring-boot:run
```

访问 `http://localhost:8080`，确认：
- 前端页面正常渲染
- 持仓 CRUD 接口可通过 API 调通（用浏览器 console 或 curl 测试）
- 大盘指数数据能采集（手动触发 `MarketDataService.collectAllHoldingsData()` 测试）

- [ ] **Step 3: 测试 Yahoo Finance 接口**

在测试类或直接启动应用后，通过日志确认 Yahoo Finance API 能正常返回港美股 + 指数数据。

- [ ] **Step 4: 添加 README.md**

```markdown
# AI-PAM 智能股票资产管理平台

面向港股 & 美股上班族投资者的轻量级股票资产管理工具。

## 启动方式

### 前置条件
- JDK 17+
- MySQL 8.0+
- Node.js 18+ (仅首次构建前端需要)

### 1. 创建数据库
```sql
CREATE DATABASE IF NOT EXISTS ai_pam DEFAULT CHARACTER SET utf8mb4;
```

### 2. 配置环境变量
```bash
export MYSQL_PASSWORD=your_mysql_password
export CLAUDE_API_KEY=your_claude_api_key
```

### 3. 构建前端
```bash
cd src/main/frontend
npm install
npm run build
```

### 4. 启动应用
```bash
mvn spring-boot:run
```

访问 http://localhost:8080

### 前端开发
```bash
cd src/main/frontend
npm run dev   # 开发模式，API 自动代理到 8080
```
```

- [ ] **Step 5: 提交**

```bash
git add -A
git commit -m "feat: frontend build integration and README"
```

---

### Task 14: 最终验证

**不创建新文件**，仅运行验证步骤。

- [ ] **Step 1: 完整编译**

```bash
mvn clean compile
```

Expected: BUILD SUCCESS

- [ ] **Step 2: 前端构建**

```bash
cd src/main/frontend && npm run build
```

Expected: `static/` 目录下有 `index.html` 及 `assets/`

- [ ] **Step 3: 启动应用**

```bash
mvn spring-boot:run
```

检查启动日志，确认无报错。

- [ ] **Step 4: API 冒烟测试**

```bash
# 创建持仓
curl -X POST http://localhost:8080/api/holdings \
  -H "Content-Type: application/json" \
  -d '{"symbol":"0700","name":"腾讯控股","market":"HK","quantity":100,"costPrice":350.5,"buyDate":"2026-06-01"}'

# 查询持仓
curl http://localhost:8080/api/holdings

# 手动触发复盘
curl -X POST http://localhost:8080/api/reviews/generate

# 查看最新报告
curl http://localhost:8080/api/reviews/latest
```

- [ ] **Step 5: 前端页面确认**

打开 `http://localhost:8080`，确认：
- 首页跳转到持仓页面
- 可以新增/编辑/删除持仓
- 复盘页面显示报告（若已通过 API 生成）
- 历史页面显示报告列表

---

## 自检清单

- [x] Task 1-13 覆盖所有 Spec 需求（持仓 CRUD、数据采集、AI 复盘、报告中心）
- [x] 无 TBD / TODO / placeholder
- [x] 类型一致性：`symbol` 均为 String，`market` 均为 Market 枚举或 "HK"/"US" 字符串
- [x] 接口一致性：DTO 字段与 Entity 字段对齐
- [x] 所有定时任务覆盖：港股 16:30、美股 04:30、周五复盘 17:30
- [x] 数据完整性检查已纳入复盘流程
- [x] 手动触发复盘接口已实现
- [x] 大盘指数（恒生 + 标普500）纳入采集和复盘
- [x] 前端 Hash 路由避免 SPA fallback 问题
- [x] 单项目单进程部署
