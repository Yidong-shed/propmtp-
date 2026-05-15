# PromptForge — AI Prompt 协作开发与管理平台

面向团队的 LLM Prompt 工程化管理平台：统一管理、在线调试、版本控制、多模型对比。

## 技术栈

| 层 | 技术 |
|----|------|
| 后端 | Spring Boot 3.4.5 + Java 17 + MySQL 8.0 + Redis 7 |
| 前端 | React 19 + TypeScript + Ant Design 5 + Zustand + Vite 6 |
| 认证 | Spring Security + JWT 双 Token (access 15min / refresh 7d) |
| LLM | DeepSeek / OpenAI / Anthropic 多模型统一接入 |
| 部署 | Docker Compose 一键启动 |

## 快速启动（Docker Compose，推荐）

```bash
# 1. 克隆项目
git clone git@github.com:Yidong-shed/propmtp-.git
cd propmtp-

# 2. 配置环境变量
cp .env.example .env
# 编辑 .env，至少填入一个 LLM API Key（DeepSeek / OpenAI / Anthropic）

# 3. 一键启动（MySQL + Redis + 后端 + 前端）
docker-compose up -d

# 4. 访问
# 前端: http://localhost
# API 文档: http://localhost:8080/swagger-ui.html
```

首次启动后端会自动通过 Flyway 创建数据库表。注册任意账号即可使用。

## 开发环境启动（前后端分开跑）

### 前置条件
- JDK 17+
- Node.js 20+
- MySQL 8.0+
- Redis 7+

### 启动数据库

```bash
docker-compose up -d mysql redis
```

MySQL 默认端口 3306，用户名/密码: root/root，数据库: promptforge。

### 启动后端

```bash
cd backend

# Windows
set DEEPSEEK_API_KEY=sk-your-key
gradlew.bat bootRun

# macOS / Linux
export DEEPSEEK_API_KEY=sk-your-key
./gradlew bootRun

# 后端运行在 http://localhost:8080
# Swagger: http://localhost:8080/swagger-ui.html
```

### 启动前端

```bash
cd frontend
npm install
npm run dev

# 前端运行在 http://localhost:3000
# Vite 自动代理 /api 请求到 localhost:8080
```

## 环境变量

| 变量 | 说明 | 默认值 |
|------|------|--------|
| `DB_HOST` | MySQL 地址 | localhost |
| `DB_PORT` | MySQL 端口 | 3306 |
| `DB_NAME` | 数据库名 | promptforge |
| `DB_USER` | 数据库用户 | root |
| `DB_PASSWORD` | 数据库密码 | root |
| `REDIS_HOST` | Redis 地址 | localhost |
| `REDIS_PORT` | Redis 端口 | 6379 |
| `JWT_ACCESS_SECRET` | Access Token 签名密钥 | 有默认值（生产请更换） |
| `JWT_REFRESH_SECRET` | Refresh Token 签名密钥 | 有默认值（生产请更换） |
| `DEEPSEEK_API_KEY` | DeepSeek API Key | - |
| `OPENAI_API_KEY` | OpenAI API Key | - |
| `ANTHROPIC_API_KEY` | Anthropic API Key | - |

> 至少配置一个 LLM API Key 才能使用调试功能。

## 项目结构

```
prompt-forge/
├── docker-compose.yml          # Docker Compose 编排
├── .env.example                # 环境变量模板
├── docs/
│   ├── 技术文档.md              # 完整技术文档
│   └── 测试用例报告.md          # 端到端测试 (37/37 通过)
├── sql/
│   └── init.sql                # 数据库初始化脚本
├── backend/                    # Spring Boot 后端
│   ├── Dockerfile
│   ├── build.gradle
│   └── src/main/
│       ├── resources/
│       │   ├── application.yml
│       │   └── db/migration/   # Flyway 迁移
│       └── java/com/promptforge/
│           ├── controller/     # REST Controller (5个)
│           ├── service/        # 业务逻辑 (5个)
│           ├── llm/            # LLM Provider 抽象层
│           ├── entity/         # JPA Entity (7个)
│           ├── dto/            # 请求/响应 DTO
│           ├── repository/     # JPA Repository (7个)
│           ├── security/       # JWT 认证
│           ├── config/         # Spring Security 配置
│           └── exception/      # 全局异常处理
└── frontend/                   # React 前端
    ├── Dockerfile
    ├── nginx.conf
    ├── package.json
    └── src/
        ├── pages/              # 路由页面 (5个)
        ├── components/         # 通用组件
        ├── stores/             # Zustand 状态管理 (3个)
        ├── api/                # API 封装 + 拦截器
        └── types/              # TypeScript 类型定义
```

## API 概览（21 个端点）

| 模块 | 端点 | 说明 |
|------|------|------|
| 认证 | `/api/auth/{register,login,refresh,logout,me,users}` | JWT 双 Token 认证 |
| 仪表盘 | `/api/dashboard` | 统计数据聚合 |
| 项目 | `/api/projects/*` | CRUD + 成员管理 |
| Prompt | `/api/prompts/*` | CRUD + 版本历史 + 回滚 + Diff |
| 调试 | `/api/debug/{run,run/stream}` | LLM 调试 + SSE 流式输出 |

详见 Swagger: http://localhost:8080/swagger-ui.html
