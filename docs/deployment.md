# 校园智学助手部署手册

本文档说明校园智学助手（campus-study v0.2.0）从零环境到可访问的部署步骤，包含本机直接部署与 Docker Compose 容器化部署两种方式。

> 说明：本机（Windows 11）已验证「MySQL + Redis + 后端 jar + 前端 dist + Nginx」链路；本机未安装 Docker 引擎，`backend/Dockerfile`、`frontend/Dockerfile`、`docker-compose.yml` 已完成静态校验并在仓库中提供，但未在本机实际执行镜像构建与容器启动。

## 1. 环境要求

| 组件 | 版本要求 | 本项目默认端口 | 说明 |
|---|---|---|---|
| JDK | 17 | — | 后端编译与运行 |
| Maven | 3.9.x | — | 后端依赖管理与打包 |
| Node.js | 20+（实测 22.23.4） | — | 前端构建与开发服务器 |
| MySQL | 8.0 | 3307 | 数据库 `campus_study`，utf8mb4 |
| Redis | 7.x（实测 7.2.16） | 6380 | 资料详情缓存 |
| Nginx | 1.24+（实测 1.26.3） | 8088 | 托管前端静态资源并反向代理 `/api`（可选） |
| Docker / Compose | Docker 24+、Compose v2 | 8088（宿主机入口） | 容器化部署（可选，未在本机实测） |

仓库目录说明：

- `backend/`：Spring Boot 3.3.5 后端，含 `Dockerfile`、`.dockerignore`
- `frontend/`：Vue 3 + Vite 5 前端，含 `Dockerfile`、`.dockerignore`、`nginx.conf`
- `sql/campus_study.sql`：建库建表与初始化数据脚本
- `docker-compose.yml`、`.env.example`：四服务编排配置与环境变量样例
- `docs/`：部署手册、用户手册、AI 接口说明等文档

## 2. 方式一：本机直接部署（已实测）

### 2.1 初始化数据库

启动 MySQL 8.0（端口 3307），执行初始化脚本（脚本内已包含 `CREATE DATABASE campus_study` 与 `USE`）：

```bash
mysql -h 127.0.0.1 -P 3307 -u root -p < sql/campus_study.sql
```

> 脚本面向全新数据库；对已有数据的库重复执行可能因表已存在而失败。导入后应存在 `sys_user`、`course`、`study_material`、`trade_order`、`ai_chat_record`、`community_post` 等表。

### 2.2 启动 Redis

在 Redis 7.x 目录启动服务（本机使用 6380 端口，数据目录按实际环境指定），并用 `redis-cli -p 6380 ping` 确认返回 `PONG`。

### 2.3 构建并启动后端

```bash
cd backend
mvn -DskipTests package
export MYSQL_PASSWORD=<你的MySQL root密码>
export UI_AUTO_OPEN=false
java -jar target/campus-study-0.2.0.jar
```

启动成功后：

- 后端接口：`http://localhost:8080/api/...`
- 接口文档：`http://localhost:8080/doc.html`（Knife4j，OpenAPI JSON 为 `/v3/api-docs`）
- 后端默认连接 `jdbc:mysql://127.0.0.1:3307/campus_study` 与 `127.0.0.1:6380`，可通过环境变量覆盖（见第 4 节）

### 2.4 构建前端

```bash
cd frontend
npm ci
npm run build        # 产物在 frontend/dist
```

如需开发调试，可用 `npm run dev`，Vite 在 5173 端口启动并把 `/api` 代理到 `127.0.0.1:8080`。

### 2.5 配置 Nginx 反向代理

仓库里的 `frontend/nginx.conf` 是容器版配置，上游为 `http://backend:8080`；本机 Nginx 部署时需将上游改为 `http://127.0.0.1:8080`，并把 `root` 指向前端 `dist` 的绝对路径，示例：

```nginx
server {
    listen 8088;
    server_name localhost;
    root   D:/XueXiRuanJian/campus-study/frontend/dist;  # 改为实际 dist 路径
    index  index.html;
    client_max_body_size 20m;

    location = /index.html {
        add_header Cache-Control "no-cache, no-store, must-revalidate";
    }

    location ^~ /api/ {
        proxy_pass http://127.0.0.1:8080;
        proxy_http_version 1.1;
        proxy_set_header Host $http_host;          # 必须保留端口，否则同源 POST 会被后端判定跨域
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_connect_timeout 5s;
        proxy_read_timeout 65s;
    }

    location /assets/ {
        add_header Cache-Control "public, max-age=604800, immutable";
        try_files $uri =404;
    }

    location / {
        try_files $uri $uri/ /index.html;          # Vue Router history 模式回落
    }
}
```

校验并启动（Windows 下在 Nginx 解压目录执行）：

```bash
nginx.exe -t -c conf/nginx-local.conf
nginx.exe -c conf/nginx-local.conf
```

### 2.6 验证

```bash
curl -i http://127.0.0.1:8088/                     # 200，text/html，页面标题「校园智学助手」
curl -i http://127.0.0.1:8088/materials/11999      # 200，刷新深链路由返回 index.html
curl -X POST http://127.0.0.1:8088/api/auth/login \
  -H "Content-Type: application/json" -d '{"username":"<用户名>","password":"<密码>"}'
# 返回 {"code":200,"message":"success","data":{"token":"...","userId":...}}
```

再用浏览器访问 `http://localhost:8088`，注册/登录后应能正常看到首页统计、热门资料、资料列表与详情页。

## 3. 方式二：Docker Compose 部署（配置已提供，未本机实测）

```bash
cp .env.example .env
# 修改 .env 中的 MYSQL_ROOT_PASSWORD、JWT_SECRET，按需填写 AI_API_KEY
docker compose up -d --build
```

如只需重新构建后端并启动：

```bash
docker compose up -d --build backend nginx
```

编排包含 4 个服务：

| 服务 | 镜像/构建 | 说明 |
|---|---|---|
| `mysql` | `mysql:8.0` | 首次启动自动执行 `/docker-entrypoint-initdb.d/01-campus_study.sql`；数据存 `mysql-data` 卷；`mysqladmin ping` 健康检查 |
| `redis` | `redis:7.2-alpine` | 开启 AOF 持久化，数据存 `redis-data` 卷；`redis-cli ping` 健康检查 |
| `backend` | 由 `backend/Dockerfile` 两阶段构建 | 待 `mysql`、`redis` 健康后启动；环境变量覆盖数据源与 Redis 地址；`uploads` 卷挂载到 `/app/uploads`；健康检查请求 `POST /api/auth/login` |
| `nginx` | 由 `frontend/Dockerfile` 构建 | Node 22 阶段构建 `dist`，复制到 `nginx:1.27-alpine`，使用 `frontend/nginx.conf`；待 `backend` 健康后启动 |

访问入口：`http://localhost:8088`（`WEB_PORT` 可改）；接口文档：`http://localhost:8080/doc.html`（`BACKEND_PORT` 可改）。

> 注意：
> 1. MySQL 初始化脚本只在数据卷为空时执行一次；修改脚本后如需重新初始化，应先备份并手动清理 `mysql-data` 卷。
> 2. `docker compose down -v` 会删除数据库、Redis 与上传文件三个数据卷，请谨慎执行。
> 3. 后端镜像构建阶段需要联网下载 Maven 依赖；前端镜像构建阶段需要联网执行 `npm ci`。

## 4. 配置项说明

后端配置位于 `backend/src/main/resources/application.yml`，支持通过环境变量覆盖：

| 配置项 / 环境变量 | 默认值 | 是否必需 | 作用 |
|---|---|---|---|
| `MYSQL_PASSWORD` | 空 | **是** | MySQL `root` 密码，映射到 `spring.datasource.password` |
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://127.0.0.1:3307/campus_study?...` | 否 | 数据源地址；Compose 中改为 `mysql:3306` |
| `SPRING_DATA_REDIS_HOST` / `SPRING_DATA_REDIS_PORT` | `127.0.0.1` / `6380` | 否 | Redis 地址；Compose 中改为 `redis` / `6379` |
| `JWT_SECRET` | 内置默认字符串 | 生产必需 | JWT 签名密钥，生产环境必须替换为长随机字符串 |
| `AI_API_KEY` | 空 | 否 | DeepSeek API Key；留空时 AI 答疑启用本地演示模式（不联网，回答带【演示模式】标记） |
| `AI_BASE_URL` / `AI_MODEL` | `https://api.deepseek.com/v1` / `deepseek-chat` | 否 | 大模型接口地址与模型名 |
| `UI_AUTO_OPEN` | `true` | 服务器/容器建议 `false` | 启动后是否调用系统默认浏览器打开 `UI_URL`；无桌面环境会自动跳过 |
| `UI_URL` | `http://localhost:5173` | 否 | 自动打开的前端地址 |
| `SERVER_PORT` | `8080` | 否 | 后端监听端口 |
| `campus.upload.path` | `./uploads` | 否 | 上传图片保存目录；容器内为 `/app/uploads` |

`.env.example` 中的 Compose 变量：`MYSQL_ROOT_PASSWORD`（MySQL root 密码，同时作为后端数据库密码）、`JWT_SECRET`、`AI_API_KEY`、`AI_MODEL`、`WEB_PORT`（默认 8088）、`BACKEND_PORT`（8080）、`MYSQL_PORT`（3307）、`REDIS_PORT`（6380）。

## 5. 常见故障排查

| 现象 | 可能原因 | 处理方式 |
|---|---|---|
| 启动报 `Port 8080 was already in use` | 8080 已被 IDEA 或其他进程占用 | 结束占用进程（如 `netstat -ano` 查 PID 后 `taskkill /PID <pid> /F`），或通过 `SERVER_PORT` 换端口并同步修改 Nginx 上游 |
| 启动报数据库连接失败 / `Access denied` | MySQL 未启动、端口不是 3307、`MYSQL_PASSWORD` 未设置或密码错误 | 确认 MySQL 监听 3307，导出 `MYSQL_PASSWORD` 后重启；检查 `SPRING_DATASOURCE_URL` |
| 启动报 Redis 连接失败 | Redis 未启动或端口不是 6380 | 启动 Redis 并用 `redis-cli -p 6380 ping` 验证；检查 `SPRING_DATA_REDIS_*` |
| 页面刷新或直接访问 `/materials/1` 返回 404 | Nginx 缺少 history 回落 | 确认 `location /` 包含 `try_files $uri $uri/ /index.html;` |
| 通过 Nginx 访问，点击登录返回 403 | `proxy_set_header Host $host` 丢失端口，浏览器带 `Origin` 的同源 POST 被后端 CORS 拒绝 | 改为 `proxy_set_header Host $http_host;` 后重载 Nginx |
| 静态资源更新后页面仍是旧版 | `index.html` 被缓存 | 保持 `location = /index.html` 的 `no-cache` 配置，带哈希的 `assets` 可长期缓存 |
| `GET /doc.html` 404 或启动报 `NoSuchMethodError` / `ClassNotFoundException` | Knife4j 与 SpringDoc / Spring Boot 版本不匹配 | 按 pom 中已实测组合：Knife4j 4.5.0 + 内置 SpringDoc 2.3.0 + Spring Boot 3.3.5 |
| AI 答疑提示“AI 服务鉴权失败，请检查 AI_API_KEY 配置” | 配置了错误的 `AI_API_KEY` | 修正或清空 `AI_API_KEY` 使用演示模式 |
| AI 答疑提示 429 / 超时（5001） | 触发模型服务限流、网络不可达或上游超时 | 稍后重试；检查 `AI_BASE_URL` 与网络；确认前端超时与 Nginx `proxy_read_timeout` 足够 |
| 容器启动后日志提示“当前环境不支持自动打开浏览器” | 容器内无桌面环境 | 正常现象，设置 `UI_AUTO_OPEN=false` 即可，不影响服务 |
| 上传图片失败 | 上传目录无写权限、文件超过 5MB 或格式不支持 | 检查 `campus.upload.path` 目录权限；仅支持 jpg/jpeg/png/webp 且 ≤5MB |

## 6. 变更记录

- v0.2.0：新增 Dockerfile、.dockerignore、docker-compose.yml、Nginx 配置、Knife4j 接口文档（4.5.0）、部署手册与用户手册；本机完成 Nginx 8088 反向代理实测与 Knife4j `/doc.html` 实测。
