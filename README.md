# APM Lite - 轻量级 API 性能监控平台

## 📋 项目简介

APM Lite 是一套**轻量、自托管、零侵入**的 API 性能监控与告警平台，专为 Java 微服务架构设计。

### 核心特性

- 🔌 **零侵入接入** — Spring Boot Starter 自动埋点，5 分钟完成接入
- 📊 **实时监控** — 秒级 QPS / 错误率 / 百分位统计
- 🔍 **智能分析** — 慢接口 Top、错误聚合、应用拓扑
- 🚨 **阈值告警** — 多级告警 + Webhook 推送（飞书/钉钉/Slack）
- 🐳 **一键部署** — Docker Compose 一键启动

---

## 🏗️ 项目结构

```
apm-lite/
├── apm-server/                  # 后端服务（Spring Boot 3.2）
│   ├── src/main/java/com/apm/
│   │   ├── common/              # 公共模块（配置、工具、异常处理）
│   │   ├── auth/                # 认证鉴权（JWT）
│   │   ├── admin/               # 系统管理（应用/用户/规则 CRUD）
│   │   ├── ingest/              # 数据采集（/api/ingest）
│   │   ├── stats/               # 统计分析（实时+离线聚合）
│   │   └── alert/               # 告警引擎（规则评估+Webhook）
│   └── sql/init.sql             # 数据库初始化脚本
├── apm-sdk/                     # SDK（Spring Boot Starter）
│   └── src/main/java/com/apm/sdk/
│       ├── core/                # 核心引擎（队列、上报、Trace）
│       ├── interceptor/         # 拦截器（Servlet/RestTemplate/DataSource）
│       ├── api/                 # 自定义埋点 API
│       └── autoconfigure/       # 自动配置
├── apm-dashboard/               # 前端看板（Vue 3 + ECharts）
│   └── src/
│       ├── views/               # 页面组件
│       ├── layout/              # 布局组件
│       ├── router/              # 路由
│       └── utils/               # 工具（API 封装）
├── nginx/nginx.conf             # Nginx 配置
└── docker-compose.yml           # Docker 编排
```

---

## 🚀 快速开始

### 环境要求

- JDK 17+
- MySQL 8.0+
- Redis 7+
- Node.js 18+（前端开发）

### 1. 数据库初始化

```bash
mysql -u root -p < apm-server/sql/init.sql
```

### 2. 启动后端

```bash
cd apm-server
mvn clean package -DskipTests
java -jar target/apm-server-1.0.0.jar
```

### 3. 启动前端

```bash
cd apm-dashboard
npm install
npm run dev
```

### 4. Docker Compose 一键部署

```bash
cd apm-lite
docker-compose up -d
```

访问 http://localhost 即可打开看板。

### 5. 默认账号

| 用户名 | 密码 | 角色 |
| --- | --- | --- |
| admin | admin123 | 管理员 |

---

## 📦 SDK 接入指南

### Maven 依赖

```xml
<dependency>
    <groupId>com.apm</groupId>
    <artifactId>apm-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

### 配置

```yaml
apm:
  agent:
    service-name: my-service          # 应用名
    server-url: http://localhost:8080  # APM Server 地址
    app-key: app_xxx                  # 应用 Key（从平台获取）
    app-secret: sk_xxx               # 应用 Secret
```

### 自定义埋点

```java
import com.apm.sdk.api.ApmClient;

// 追踪一段业务逻辑
String result = ApmClient.trace("orderProcessing", () -> {
    return processOrder();
});
```

---

## 📡 API 接口文档

详见 [API调用文档](API调用文档.md)

### 核心接口

| 接口 | 方法 | 说明 | 鉴权 |
| --- | --- | --- | --- |
| `/api/ingest` | POST | SDK 数据上报 | HMAC |
| `/api/heartbeat` | POST | SDK 心跳 | HMAC |
| `/api/stats/realtime` | GET | 实时大盘 | JWT |
| `/api/stats/trend` | GET | 趋势数据 | JWT |
| `/api/endpoints/top` | GET | 接口排行 | JWT |
| `/api/errors/groups` | GET | 错误聚合 | JWT |
| `/api/auth/login` | POST | 登录 | 无 |
| `/api/admin/apps` | CRUD | 应用管理 | JWT(admin) |
| `/api/admin/rules` | CRUD | 告警规则 | JWT(admin) |

---

## 🔧 技术栈

| 层级 | 技术 |
| --- | --- |
| 后端 | Spring Boot 3.2 + MyBatis-Plus 3.5 |
| 数据库 | MySQL 8.0 |
| 缓存 | Redis 7 |
| 前端 | Vue 3 + Vite + Element Plus |
| 图表 | ECharts 5 |
| 部署 | Docker + Docker Compose + Nginx |

---

## 📄 相关文档

- [需求文档（优化版）](02-API性能监控看板-需求文档-优化版.md)
- [关键技术文档](关键技术文档.md)
- [API 调用文档](API调用文档.md)
- [项目计划书](项目计划书.md)

---

## 📝 License

MIT License
