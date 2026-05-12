# Sprint 7-8 交付摘要

## 1. 本轮完成内容

### 成绩分析与教学复盘
- 学生端已支持个人成绩报告、知识点画像、试卷回顾。
- 教师端已支持考试整体分析、风险题定位、知识点掌握情况查看。

### 性能与稳定性
- 刷题题目列表接入 Redis 缓存，并在题库变更时执行定向失效。
- 刷题积分榜、考试成绩榜已基于 Redis ZSET 落地。
- 登录接口增加滑动窗口限流。
- 考试提交保留 Redis 防重复提交锁。

### 部署与运维
- Docker Compose 已编排 `nginx + quiz-backend + mongo + redis`。
- Nginx 提供单页应用路由回退、API 代理、静态资源长缓存。
- 容器编排包含健康检查、自动重启、只读数据挂载和 JVM 参数。

## 2. 本次新增交互

### 学生端
- 学习首页新增“快捷挑战”预设，可一键进入顺序热身、随机抽查、高难冲刺。
- 学习首页新增排行榜卡片，可切换刷题积分榜 / 考试成绩榜，并显示自己的位置。
- 成绩中心新增趋势自动回放。
- 刷题页新增键盘快捷操作：`Enter`、`N`、`Esc`。

### 教师端
- 控制台新增课堂榜单，可切换刷题积分榜 / 考试成绩榜。
- 控制台新增教学提示卡，会随榜单聚焦对象动态变化。
- 成绩分析页新增“自动巡检”，可自动轮播风险题或知识点焦点。

## 3. 当前接口增补

- `GET /api/analytics/rankings/practice`
- `GET /api/analytics/rankings/exam`
- `GET /api/analytics/my-scores`
- `GET /api/analytics/my-scores/{scoreRecordId}/review`
- `GET /api/analytics/student/report`
- `GET /api/exams/student/available`
- `GET /api/exams/student/{id}`
- `POST /api/exams/submit`

## 4. 仍建议在生产环境补充

- HTTPS 证书挂载与 80 -> 443 强制跳转。
- Prometheus / Grafana 监控。
- 更完整的压测结果归档与告警策略。
