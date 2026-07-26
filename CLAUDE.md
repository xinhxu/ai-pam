# AI-PAM 智能股票资产管理平台

> Claude Code 项目上下文文件。每当你打开这个项目时，先读这个文件。

## 一句话概括

面向港股 & 美股上班族投资者的轻量级股票资产管理工具。平时自动采集行情和新闻，每周五通过 Claude API 生成 AI 复盘报告。

## 技术栈

- **后端:** Spring Boot 3.4 + Spring Data JPA + MySQL
- **前端:** Vue 3 + Element Plus + Vite（编译至 src/main/resources/static/）
- **数据源:** Yahoo Finance（免费行情 + 新闻）
- **AI:** Claude API（周复盘报告）
- **构建:** Maven，单项目单进程，前端构建产物已提交到 static/

## 启动方式

```bash
# 1. 建库
# CREATE DATABASE IF NOT EXISTS ai_pam DEFAULT CHARACTER SET utf8mb4;

# 2. 设环境变量
# export MYSQL_PASSWORD=xxx
# export CLAUDE_API_KEY=sk-ant-xxx

# 3. 启动
mvn spring-boot:run
# 打开 http://localhost:8080
```

## 项目结构

```
src/main/java/com/aipam/
├── controller/    HoldingController, ReviewController, GlobalExceptionHandler
├── service/       HoldingService, MarketDataService, NewsService, ReviewService
├── scheduler/     DataCollectionScheduler（港股16:30，美股04:30，周五复盘17:30）
├── entity/        Holding, MarketData, StockNews, ReviewReport, Market
├── repository/    4个 JPA Repository
└── dto/           HoldingRequest, ClaudeMessageRequest, YahooChartResponse

src/main/frontend/   Vue 3 源码（3个页面：持仓管理、复盘报告、历史报告）
```



## API 端点

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/holdings | 持仓列表 |
| POST | /api/holdings | 新增持仓 |
| PUT | /api/holdings/{id} | 编辑持仓 |
| DELETE | /api/holdings/{id} | 删除持仓 |
| GET | /api/reviews | 历史报告列表 |
| GET | /api/reviews/latest | 最新复盘报告 |
| GET | /api/reviews/{id} | 报告详情 |
| POST | /api/reviews/generate | 手动生成复盘 |

## 设计文档

- 设计规格：`docs/superpowers/specs/2026-07-26-ai-pam-design.md`
- 实现计划：`docs/superpowers/plans/2026-07-26-ai-pam-implementation.md`
