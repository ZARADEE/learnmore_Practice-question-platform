# 快速启动指南

## 前置要求

### 方式一：Docker部署（推荐）

只需安装：
- Docker Desktop（Windows/Mac）或 Docker Engine（Linux）
- Docker Compose v2（通常随Docker一起安装）

### 方式二：本地开发

需要安装：
- JDK 17+
- Maven 3.8+
- Node.js 18+
- MongoDB 7.0+
- Redis 7.x

## Docker一键部署（5分钟）

部署脚本会自动构建前端与后端镜像，并把仓库根目录下的 `quiz-data/` 挂载到后端容器，不需要先在主机手工执行 `npm install` 或 `npm run build`。

### Windows用户

```powershell
# 双击运行或在PowerShell中执行
.\deploy.bat
```

### Linux/Mac用户

```bash
# 赋予执行权限
chmod +x deploy.sh

# 运行部署脚本
./deploy.sh
```

### 验证部署

```bash
# 查看所有容器状态
docker compose ps

# 应该看到4个容器都在运行：
# - nginx
# - quiz-backend
# - mongo
# - redis
```

### 访问系统

打开浏览器访问：
- 🌐 前端界面: http://localhost
- 🔧 后端API: http://localhost:8080
- 📚 Swagger文档: http://localhost/swagger-ui.html

## 本地开发模式

### 1. 启动MongoDB和Redis

#### 使用Docker（推荐）
```bash
docker run -d --name mongo -p 27017:27017 mongo:7.0
docker run -d --name redis -p 6379:6379 redis:7-alpine
```

#### 或使用本地安装
```bash
# 启动MongoDB
mongod --dbpath /data/db

# 启动Redis
redis-server
```

### 2. 启动后端

```bash
cd quiz-platform

# 编译项目
mvn clean install

# 运行应用
mvn -f quiz-app/pom.xml spring-boot:run
```

后端将在 http://localhost:8080 启动

### 3. 启动前端

```bash
cd quiz-frontend

# 安装依赖
npm install

# 开发模式
npm run dev
```

前端将在 http://localhost:5173 启动

## 初始数据

### 创建管理员账号

系统首次启动时，可以通过注册接口创建第一个用户，然后手动在数据库中设置为ADMIN角色：

```javascript
// 在MongoDB中执行
use quiz_db

db.users.updateOne(
  { username: "your_username" },
  { $set: { role: "ADMIN" } }
)
```

### 导入示例题目

项目已包含示例题目数据在 `quiz-data/questions/` 目录，可通过管理后台的批量导入功能导入。

## 常用操作

### Docker环境

```bash
# 查看日志
docker compose logs -f quiz-backend

# 重启服务
docker compose restart

# 停止服务
docker compose down

# 重新构建并启动
docker compose up -d --build

# 删除所有数据（谨慎使用）
docker compose down -v
```

### 本地开发

```bash
# 后端热重载
mvn -f quiz-app/pom.xml spring-boot:run

# 前端热重载
npm run dev
```

## 测试账号

系统提供以下测试账号（需要先注册或从示例数据导入）：

### 学生账号
- 用户名: student1
- 密码: 123456
- 角色: STUDENT

### 管理员账号
- 用户名: admin
- 密码: admin123
- 角色: ADMIN

## 功能测试

### 学生端功能
1. 注册/登录
2. 选择课程开始刷题
3. 参加在线考试
4. 查看成绩报告
5. 浏览错题本

### 管理端功能
1. 题库管理（增删改查）
2. 智能组卷
3. 发布考试
4. 查看成绩分析
5. 用户管理

## 故障排查

### 问题1：端口被占用

```bash
# 检查端口占用
netstat -ano | findstr :8080  # Windows
lsof -i :8080                  # Linux/Mac

# 修改端口
# 后端：修改 application.yml 中的 server.port
# 前端：修改 vite.config.ts 中的 server.port
```

### 问题2：MongoDB连接失败

```bash
# 检查MongoDB是否运行
docker compose ps mongo

# 查看MongoDB日志
docker compose logs mongo

# 测试连接
mongo mongodb://localhost:27017/quiz_db
```

### 问题3：Redis连接失败

```bash
# 检查Redis是否运行
docker compose ps redis

# 测试连接
docker compose exec redis redis-cli ping
# 应该返回 PONG
```

### 问题4：前端无法访问后端

默认情况下，前端会直接请求同源 `/api`；本地开发模式下由 Vite 自动代理到 `http://localhost:8080`。如果你手动设置过 `VITE_API_BASE_URL`，请确认它没有指向错误地址。

## 性能优化建议

详细优化方案请参考 [PERFORMANCE_GUIDE.md](./PERFORMANCE_GUIDE.md)

### 快速优化清单
- [x] MongoDB索引已配置
- [x] Redis缓存已启用
- [x] 排行榜与登录限流已接通
- [x] Nginx静态资源缓存
- [x] JVM参数调优
- [ ] 启用HTTPS（生产环境）
- [ ] 配置CDN（可选）

## 下一步

1. 📖 阅读完整文档：[README.md](./README.md)
2. 📊 了解性能优化：[PERFORMANCE_GUIDE.md](./PERFORMANCE_GUIDE.md)
3. 📝 查看开发总结：[WEEK7_8_SUMMARY.md](./WEEK7_8_SUMMARY.md)
4. 🔧 API文档：访问 http://localhost/swagger-ui.html

## 获取帮助

如遇到问题：
1. 查看日志：`docker compose logs -f`
2. 检查容器状态：`docker compose ps`
3. 查阅常见问题章节
4. 提交Issue到项目仓库

---

**祝使用愉快！** 🎉
