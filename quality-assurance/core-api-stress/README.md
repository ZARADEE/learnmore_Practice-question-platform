# 核心接口压力测试脚本

本目录用于放置刷题平台核心接口的自动化验证与压力测试脚本，默认覆盖以下场景：

- 认证登录
- 学生获取课程
- 顺序刷题与提交答案
- 管理员组卷、发布试卷
- 学生获取考试并交卷
- 管理端查看考试分析

## 目录说明

- `qa_smoke_and_seed.js`
  - Node.js 冒烟脚本。
  - 自动登录管理员与学生。
  - 自动补充一门可用于顺序刷题和考试流转的 QA 课程与题目。
  - 自动执行刷题、组卷、发布、交卷、分析链路。
- `k6_core_api_load.js`
  - k6 压测脚本。
  - 适合在具备 `k6` 的环境中对登录、课程、刷题、排行榜等接口做压力测试。
- `config.example.json`
  - 脚本参数模板。
- `run_stress.ps1`
  - Windows PowerShell 运行入口。

## 前置条件

1. 后端服务已启动。
2. MongoDB 与 Redis 已可用。
3. 若执行 `k6` 脚本，需提前安装 `k6`。

## 推荐启动方式

本仓库可直接使用本地启动：

```powershell
.\start.bat
```

如果希望隔离测试数据，建议单独指定一个测试库，例如：

```powershell
$env:SPRING_DATA_MONGODB_URI="mongodb://localhost:27017/quiz_qa_db"
cd quiz-platform
mvn -Dmaven.repo.local=..\ .m2repo -f quiz-app\pom.xml spring-boot:run
```

## 执行冒烟

```powershell
node .\quality-assurance\core-api-stress\qa_smoke_and_seed.js
```

支持环境变量：

```powershell
$env:QA_BASE_URL="http://localhost:8080"
$env:QA_ADMIN_USERNAME="admin"
$env:QA_ADMIN_PASSWORD="123456"
$env:QA_STUDENT_USERNAME="student"
$env:QA_STUDENT_PASSWORD="12345678"
node .\quality-assurance\core-api-stress\qa_smoke_and_seed.js
```

## 执行压力测试

```powershell
k6 run .\quality-assurance\core-api-stress\k6_core_api_load.js
```

可选环境变量：

```powershell
$env:BASE_URL="http://localhost:8080"
$env:STUDENT_USERNAME="student"
$env:STUDENT_PASSWORD="12345678"
$env:ADMIN_USERNAME="admin"
$env:ADMIN_PASSWORD="123456"
$env:COURSE_ID="<qa-course-id>"
k6 run .\quality-assurance\core-api-stress\k6_core_api_load.js
```

## 说明

- 脚本默认采用增量方式写入 QA 课程和 QA 题目，不会删除现有业务数据。
- `qa_smoke_and_seed.js` 会自动优先复用已存在的 QA 课程。
- 真实压力测试前建议将日志级别从 `DEBUG` 调整为 `INFO`，避免日志放大影响结果。
