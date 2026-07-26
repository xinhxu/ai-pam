# AI-PAM 智能股票资产管理平台 — 设计规格

## 项目概述

一个面向港股&美股上班族投资者的轻量级股票资产管理工具。核心思路：平时自动收集持股数据，每周五由 AI 生成结构化复盘报告，帮助用户在有限时间内快速掌握持仓状态与市场趋势。

## 技术栈

| 层 | 选型 |
|---|------|
| 后端 | Spring Boot 3 + Spring Data JPA + Spring Scheduler |
| 数据库 | MySQL 8 |
| AI 引擎 | Claude API |
| 行情数据 | Yahoo Finance 免费接口 |
| 前端 | Vue 3 (编译至 `src/main/resources/static/`，单项目单进程) |
| 构建 | Maven |

## 功能模块

### 1. 持仓管理
- 手动录入/编辑/删除持仓
- 字段：股票代码、名称、市场（港股/美股）、数量、成本价、买入日期
- 新增持仓时自动回补近 30 天历史行情数据

### 2. 数据采集（定时任务）
- **采集周期**：周一至周五
  - 港股 16:30（北京时间）拉取
  - 美股 04:30（北京时间次日凌晨）拉取
- **个股行情**：收盘价、涨跌幅、成交量
- **大盘指数**：恒生指数 + 标普 500
- **相关新闻**：持仓个股的关联新闻（标题 + 来源 + 链接）
- **数据完整性标记**：标记每日数据采集状态

### 3. AI 复盘报告
- **自动触发**：每周五（港股/美股收盘后）
- **手动触发**：界面提供"生成复盘"按钮，即时生成
- **数据完整性**：生成前校验本周数据，缺失日期在报告中标注
- **报告维度**：
  - 本周收益总览（个股盈亏、总体盈亏）
  - 个股表现分析
  - 市场趋势判断（结合指数）
  - 风险提醒
  - 操作建议
- **存档**：每份报告落库，永久可查

### 4. 报告中心
- 最新复盘报告详情
- 按周浏览历史报告列表

## 数据库设计

### holding（持仓表）
| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | |
| symbol | VARCHAR(20) | 股票代码 |
| name | VARCHAR(100) | 股票名称 |
| market | VARCHAR(10) | HK / US |
| quantity | DECIMAL | 持仓数量 |
| cost_price | DECIMAL | 成本价（原币种） |
| buy_date | DATE | 买入日期 |
| created_at | DATETIME | |
| updated_at | DATETIME | |

### market_data（行情+指数数据）
| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | |
| symbol | VARCHAR(20) | 代码（个股 或 ^HSI / ^GSPC） |
| name | VARCHAR(100) | 名称 |
| data_type | VARCHAR(10) | STOCK / INDEX |
| trade_date | DATE | 交易日期 |
| close_price | DECIMAL | 收盘价 |
| change_percent | DECIMAL | 涨跌幅% |
| volume | BIGINT | 成交量（指数可为空） |
| collected_at | DATETIME | 采集时间 |

### stock_news（新闻表）
| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | |
| symbol | VARCHAR(20) | 关联股票 |
| title | VARCHAR(500) | 新闻标题 |
| source | VARCHAR(100) | 来源 |
| url | VARCHAR(500) | 链接 |
| publish_date | DATE | 发布日期 |
| collected_at | DATETIME | 采集时间 |

### review_report（复盘报告表）
| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | |
| week_start | DATE | 周起始日期 |
| week_end | DATE | 周结束日期 |
| trigger_type | VARCHAR(10) | AUTO / MANUAL |
| missing_dates | TEXT | 缺失数据日期列表(JSON) |
| ai_report | MEDIUMTEXT | AI 完整回复 |
| created_at | DATETIME | |

## 项目结构

```
ai-pam/
├── pom.xml
├── src/
│   ├── main/java/com/aipam/
│   │   ├── AiPamApplication.java
│   │   ├── controller/
│   │   │   ├── HoldingController.java
│   │   │   └── ReviewController.java
│   │   ├── service/
│   │   │   ├── HoldingService.java
│   │   │   ├── MarketDataService.java
│   │   │   ├── NewsService.java
│   │   │   └── ReviewService.java
│   │   ├── scheduler/
│   │   │   └── DataCollectionScheduler.java
│   │   ├── repository/
│   │   │   ├── HoldingRepository.java
│   │   │   ├── MarketDataRepository.java
│   │   │   ├── StockNewsRepository.java
│   │   │   └── ReviewReportRepository.java
│   │   └── entity/
│   │       ├── Holding.java
│   │       ├── MarketData.java
│   │       ├── StockNews.java
│   │       └── ReviewReport.java
│   ├── main/resources/
│   │   ├── application.yml
│   │   └── static/          # Vue 编译产出
│   └── main/frontend/       # Vue 3 源码
│       ├── src/
│       │   ├── views/       # 页面组件
│       │   ├── api/         # 后端接口调用
│       │   └── router/      # 路由
│       └── package.json
└── README.md
```

## 关键设计决策

1. **单进程部署** — 前端编译为静态文件放入 Spring Boot `static/`，无需额外启动前端服务
2. **Yahoo Finance 免费接口** — 覆盖港美股 + 指数，无需 API Key
3. **定时采集而非实时** — 对应上班族"盘后汇总"的使用场景
4. **AI 报告结构化** — 报告维度固定，每次复盘输出格式一致，便于历史对比
5. **新增持仓回补 30 天** — 首次使用不至于数据太少，复盘有参考价值
