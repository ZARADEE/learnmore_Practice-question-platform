# readme_Deploy

## 1. 部署概览

本项目提供两种部署方式：

- Docker Compose 一键部署
- 本地开发部署

推荐优先级：

1. 演示、验收、快速复现：Docker Compose
2. 开发调试、接口联调、源码排查：本地开发部署

## 2. 环境要求

### Docker 部署

- Docker Desktop / Docker Engine
- Docker Compose v2

### 本地开发部署

- JDK 17+
- Maven 3.8+
- Node.js 18+
- MongoDB 7.0+
- Redis 7.x

## 3. 目录说明

- `quiz-platform/`
  - 后端源码，Maven 多模块
- `quiz-frontend/`
  - Vue3 前端源码
- `quiz-data/`
  - 启动时自动导入的示例数据
- `nginx/`
  - Nginx 反向代理与静态资源配置
- `docker-compose.yml`
  - 整体部署编排

## 4. Docker Compose 部署

### Windows

```powershell
.\deploy.bat
```

### Linux / macOS

```bash
chmod +x deploy.sh
./deploy.sh
```

### 默认访问地址

- 前端：`http://localhost`
- 后端 API：`http://localhost:8080`
- Swagger：`http://localhost/swagger-ui.html`

## 5. 本地开发部署

### 5.1 启动基础设施

确保 MongoDB 与 Redis 已启动：

```powershell
Test-NetConnection -ComputerName 127.0.0.1 -Port 27017
Test-NetConnection -ComputerName 127.0.0.1 -Port 6379
```

### 5.2 启动后端

```powershell
cd quiz-platform
mvn -Dmaven.repo.local=..\ .m2repo -f quiz-app\pom.xml spring-boot:run
```

或直接使用仓库根目录脚本：

```powershell
.\start.bat
```

### 5.3 启动前端

```powershell
cd quiz-frontend
npm install
npm run dev
```

前端默认地址：

- `http://localhost:5173`

## 6. 关键配置项

后端配置文件：

- `quiz-platform/quiz-app/src/main/resources/application.yml`

关键环境变量：

- `SERVER_PORT`
- `SPRING_DATA_MONGODB_URI`
- `SPRING_DATA_REDIS_HOST`
- `SPRING_DATA_REDIS_PORT`
- `JWT_SECRET`
- `JWT_ACCESS_TOKEN_EXPIRATION`
- `JWT_REFRESH_TOKEN_EXPIRATION`
- `QUIZ_DATA_PATH`

示例：

```powershell
$env:SERVER_PORT="8080"
$env:SPRING_DATA_MONGODB_URI="mongodb://localhost:27017/quiz_db"
$env:SPRING_DATA_REDIS_HOST="localhost"
$env:SPRING_DATA_REDIS_PORT="6379"
```

## 7. 数据初始化机制

项目启动后会自动执行：

- 初始化默认管理员和学生账号
- 自动导入 `quiz-data/` 目录下的课程、题目、用户数据
- 规范化题库中的难度、分值、课程关系

默认账号：

- 管理员：`admin / 123456`
- 学生：`student / 12345678`

## 8. 生产部署建议

### 配置层

- 将日志级别从 `DEBUG` 改为 `INFO`
- 替换默认 `JWT_SECRET`
- 独立设置 MongoDB、Redis 地址

### 资源层

- 后端容器建议保留 1.5G 以上内存余量
- Nginx 前置反向代理
- MongoDB 做定时备份

### 安全层

- 启用 HTTPS
- 限制管理端公网暴露
- 将 Swagger 仅开放给内网或测试环境

## 9. 部署验证清单

1. `http://localhost/swagger-ui.html` 可访问
2. 管理员与学生均可登录
3. 学生端可进入刷题页
4. 管理员可进入题库页和分析页
5. MongoDB、Redis 端口健康

## 10. 与质量保障联动

部署完成后建议执行：

```powershell
node .\quality-assurance\core-api-stress\qa_smoke_and_seed.js
```

若环境具备 `k6`，再执行：

```powershell
k6 run .\quality-assurance\core-api-stress\k6_core_api_load.js
```
