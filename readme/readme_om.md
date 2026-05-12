# readme_om

## 1. 运维目标

本项目运维重点不是复杂集群治理，而是保证教学场景下的：

- 稳定启动
- 快速定位故障
- 数据安全可恢复
- 压测和验收可重复执行

## 2. 服务清单

### 核心服务

- `quiz-backend`
- `nginx`
- `mongo`
- `redis`

### 关键端口

- `80`：前端入口
- `8080`：后端 API
- `27017`：MongoDB
- `6379`：Redis

## 3. 日常运维命令

### Docker 环境

```powershell
docker compose ps
docker compose logs -f quiz-backend
docker compose restart quiz-backend
docker compose down
```

### 本地环境

```powershell
Get-Process | Where-Object { $_.ProcessName -like '*java*' -or $_.ProcessName -like '*node*' }
Test-NetConnection -ComputerName 127.0.0.1 -Port 8080
Test-NetConnection -ComputerName 127.0.0.1 -Port 27017
Test-NetConnection -ComputerName 127.0.0.1 -Port 6379
```

## 4. 日志建议

当前后端配置中：

```yaml
logging:
  level:
    com.quiz: DEBUG
```

建议：

- 开发环境：`DEBUG`
- 联调 / 压测 / 生产：`INFO`

原因：

- 避免压测结果被日志 I/O 放大
- 降低磁盘和控制台噪音

## 5. 健康检查

后端已开放：

- `/actuator/health`
- `/actuator/info`

可用于：

- Nginx / 网关探活
- 脚本巡检
- 容器健康检查

检查方式：

```powershell
Invoke-WebRequest http://localhost:8080/actuator/health
```

## 6. 数据维护

### MongoDB

职责：

- 用户
- 课程
- 题目
- 刷题进度
- 考试成绩

备份示例：

```powershell
mongodump --host localhost --port 27017 --db quiz_db --out D:\backup\mongo
```

恢复示例：

```powershell
mongorestore --host localhost --port 27017 --db quiz_db D:\backup\mongo\quiz_db
```

### Redis

职责：

- 题目缓存
- 排行榜
- 登录限流
- 防重复提交锁

注意：

- Redis 内容可视为可重建缓存数据
- 若 Redis 故障，部分能力会退化但系统仍可继续运行

## 7. 质量巡检

建议每次上线前至少执行：

1. 登录管理员与学生
2. 学生完成一次刷题
3. 管理员创建并发布一张试卷
4. 学生完成一次交卷
5. 管理员查看一次考试分析

推荐脚本：

```powershell
node .\quality-assurance\core-api-stress\qa_smoke_and_seed.js
```

## 8. 故障排查手册

### 8.1 后端启动失败

检查：

- JDK 版本
- MongoDB / Redis 端口连通
- `quiz-data` 路径是否存在

### 8.2 登录失败

检查：

- 管理员或学生初始化账号是否存在
- JWT 配置是否异常
- Redis 限流是否误触发

### 8.3 刷题无题可取

检查：

- 课程是否有题目
- 历史导入题目的 `courseId` 与课程表是否一致
- QA 冒烟课程是否已创建

### 8.4 考试无法发布

检查：

- 试卷是否已有题目关联
- 试卷 sections 是否能从题库中选出足够题目

### 8.5 分析页报空

检查：

- 对应考试是否已经有交卷记录
- 是否存在已批改成绩

## 9. 风险提示

1. `practice_progress` 脚本索引字段与实体字段存在不一致风险，建议尽快统一到 `userId`。
2. `AnalyticsService` 主要做内存聚合，不适合超大班级长期堆积。
3. 启动自动导入机制适合教学环境，生产环境需谨慎开启。

## 10. 上线前检查单

- 配置已切换为正式数据库
- JWT 密钥已替换
- 日志级别已降为 `INFO`
- MongoDB 已完成备份演练
- QA 冒烟脚本执行通过
- 若具备环境，k6 压测已执行
