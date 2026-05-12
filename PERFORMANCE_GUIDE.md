# 性能优化与压力测试指南

## 一、后端性能优化

### 1.1 已实现的优化措施

#### Redis缓存优化
- ✅ 热点题目缓存
- ✅ 考试分数排行榜（ZSET）
- ✅ 防重复提交机制（分布式锁）
- ✅ 接口限流（滑动窗口算法）

#### 数据库优化
- ✅ MongoDB索引优化（见init-mongo.js）
- ✅ 查询条件优化（使用索引字段）
- ✅ 批量操作优化

#### 代码层面优化
- ✅ 使用Stream API进行集合操作
- ✅ 避免N+1查询问题
- ✅ 合理使用@Transactional

### 1.2 JVM参数调优

在Dockerfile中已配置：
```bash
-Xms512m -Xmx1024m
```

生产环境建议根据服务器配置调整：
```bash
-Xms2g -Xmx2g -XX:+UseG1GC -XX:MaxGCPauseMillis=200
```

## 二、压力测试方案

### 2.1 测试工具推荐

1. **Apache JMeter** - 图形化界面，功能强大
2. **wrk** - 轻量级HTTP压测工具
3. **ab (Apache Bench)** - 简单易用

### 2.2 关键接口压测

#### 登录接口
```bash
# 使用wrk测试
wrk -t12 -c400 -d30s http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"test","password":"123456"}'
```

#### 获取题目接口
```bash
wrk -t12 -c400 -d30s http://localhost:8080/api/practice/next?courseId=xxx
```

#### 提交考试接口
```bash
wrk -t4 -c100 -d60s http://localhost:8080/api/exams/submit \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d @submit_exam.json
```

### 2.3 性能指标目标

| 接口 | QPS目标 | 响应时间P95 | 错误率 |
|------|---------|-------------|--------|
| 登录 | 500/s | < 200ms | < 0.1% |
| 获取题目 | 1000/s | < 100ms | < 0.1% |
| 提交答案 | 800/s | < 150ms | < 0.1% |
| 提交考试 | 200/s | < 500ms | < 0.1% |
| 成绩查询 | 600/s | < 200ms | < 0.1% |

## 三、监控与告警

### 3.1 应用监控

建议集成以下监控：

1. **Spring Boot Actuator**
   ```yaml
   management:
     endpoints:
       web:
         exposure:
           include: health,info,metrics,prometheus
     metrics:
       export:
         prometheus:
           enabled: true
   ```

2. **Prometheus + Grafana**
   - 监控系统资源使用
   - JVM内存和GC情况
   - 接口响应时间和QPS

### 3.2 日志管理

建议使用ELK Stack：
- Elasticsearch - 日志存储
- Logstash - 日志收集
- Kibana - 日志可视化

## 四、扩展性建议

### 4.1 水平扩展

当单机性能达到瓶颈时：

1. **后端多实例部署**
   ```bash
   docker-compose up -d --scale quiz-backend=3
   ```

2. **添加负载均衡器**
   - Nginx负载均衡
   - 或使用云服务商的LB

3. **MongoDB分片**
   - 数据量超过100GB时考虑分片
   - 按courseId或userId分片

### 4.2 读写分离

- 读操作：从MongoDB副本集读取
- 写操作：主节点写入

## 五、常见问题排查

### 5.1 响应慢

1. 检查MongoDB慢查询
   ```javascript
   db.setProfilingLevel(1, 100) // 记录>100ms的查询
   db.system.profile.find().sort({ts:-1}).limit(10)
   ```

2. 检查Redis命中率
   ```bash
   redis-cli info stats | grep hit_rate
   ```

3. 检查JVM GC情况
   ```bash
   jstat -gc <pid> 1000
   ```

### 5.2 内存泄漏

1. 使用jmap分析堆内存
   ```bash
   jmap -heap <pid>
   jmap -dump:format=b,file=heap.hprof <pid>
   ```

2. 使用MAT工具分析dump文件

## 六、安全加固

### 6.1 已实现的安全措施

- ✅ JWT Token认证
- ✅ BCrypt密码加密
- ✅ RBAC权限控制
- ✅ 防重复提交
- ✅ 接口限流

### 6.2 建议补充的措施

1. **HTTPS加密**
   - 配置SSL证书
   - 强制HTTPS访问

2. **CORS配置**
   ```java
   @Configuration
   public class CorsConfig implements WebMvcConfigurer {
       @Override
       public void addCorsMappings(CorsRegistry registry) {
           registry.addMapping("/api/**")
                   .allowedOrigins("https://yourdomain.com")
                   .allowedMethods("GET", "POST", "PUT", "DELETE");
       }
   }
   ```

3. **SQL/NoSQL注入防护**
   - 使用参数化查询
   - 输入验证和过滤

4. **敏感信息脱敏**
   - 日志中不输出密码、Token
   - 错误信息不暴露堆栈

## 七、备份与恢复

### 7.1 MongoDB备份

```bash
# 备份
mongodump --host localhost --port 27017 --db quiz_db --out /backup/mongo

# 恢复
mongorestore --host localhost --port 27017 --db quiz_db /backup/mongo/quiz_db
```

### 7.2 定时备份脚本

```bash
#!/bin/bash
BACKUP_DIR="/backup/mongo/$(date +%Y%m%d_%H%M%S)"
mongodump --host mongo --port 27017 --db quiz_db --out $BACKUP_DIR
find /backup/mongo -type d -mtime +7 -exec rm -rf {} \;  # 保留7天
```

## 八、上线检查清单

- [ ] 所有单元测试通过
- [ ] 压力测试达标
- [ ] 安全扫描无高危漏洞
- [ ] 监控告警配置完成
- [ ] 备份策略配置完成
- [ ] 域名和SSL证书配置
- [ ] CDN加速静态资源
- [ ] 灰度发布方案准备
- [ ] 回滚方案准备
- [ ] 运维文档完善
