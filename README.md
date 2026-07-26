# AI-PAM 智能股票资产管理平台

面向港股 & 美股上班族投资者的轻量级股票资产管理工具。

## 功能特性

- 持仓管理：添加、编辑、删除持仓记录（港股、美股）
- 大盘指数监控：自动采集恒生指数、标普500等指数数据
- AI 智能分析：接入 Claude API，生成持仓回顾与市场洞察
- 历史记录：追踪持仓变更与 AI 分析历史

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端 | Java 17, Spring Boot 3.4, Maven |
| 前端 | Vue 3, Vite, Element Plus |
| 数据库 | MySQL 8.0+ |
| AI | Claude API (Anthropic) |
| 数据源 | Yahoo Finance API |

## 启动方式

### 前置条件

- JDK 17+
- MySQL 8.0+
- Node.js 18+（仅首次构建前端需要）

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

构建产物会自动输出到 `src/main/resources/static/`，由 Spring Boot 在运行时提供静态文件服务。

### 4. 启动应用

```bash
mvn spring-boot:run
```

访问 http://localhost:8080

### 前端开发（热重载模式）

```bash
cd src/main/frontend
npm run dev   # 开发模式，端口 3000，API 自动代理到 8080
```

## 项目结构

```
ai-pam/
├── src/main/
│   ├── java/com/aipam/       # 后端源代码
│   │   ├── controller/       # REST 控制器
│   │   ├── service/          # 业务逻辑层
│   │   ├── repository/       # 数据访问层
│   │   ├── entity/           # 实体类
│   │   └── config/           # 配置类
│   ├── resources/
│   │   ├── static/           # 前端构建产物（自动生成）
│   │   └── application.yml   # 应用配置
│   └── frontend/             # 前端源代码
│       ├── src/
│       │   ├── api/          # API 调用封装
│       │   ├── views/        # 页面组件
│       │   ├── router/       # 路由配置
│       │   ├── App.vue       # 根组件
│       │   └── main.js       # 入口文件
│       ├── index.html
│       ├── vite.config.js
│       └── package.json
├── pom.xml
└── README.md
```

## API 接口

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/holdings` | 获取所有持仓 |
| GET | `/api/holdings/{id}` | 获取单个持仓 |
| POST | `/api/holdings` | 新增持仓 |
| PUT | `/api/holdings/{id}` | 更新持仓 |
| DELETE | `/api/holdings/{id}` | 删除持仓 |
| GET | `/api/reviews` | 获取分析历史 |
| GET | `/api/reviews/latest` | 获取最新分析报告 |
| GET | `/api/reviews/{id}` | 获取单个分析报告 |
| POST | `/api/reviews/generate` | 生成 AI 持仓回顾 |
