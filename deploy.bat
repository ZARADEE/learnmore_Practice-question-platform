@echo off
chcp 65001 >nul 2>&1
echo =========================================
echo   智能刷题平台 - Docker 一键部署脚本
echo =========================================

docker --version >nul 2>&1
if errorlevel 1 (
    echo 错误: Docker未安装，请先安装Docker Desktop
    pause
    exit /b 1
)

docker compose version >nul 2>&1
if errorlevel 1 (
    echo 错误: Docker Compose v2 不可用
    pause
    exit /b 1
)

echo.
echo 步骤1: 构建并启动Docker服务...
docker compose up -d --build

echo.
echo 步骤2: 等待服务启动...
timeout /t 10 /nobreak >nul

echo.
echo 步骤3: 检查服务状态...
docker compose ps

echo.
echo =========================================
echo   部署完成！
echo =========================================
echo.
echo 访问地址：
echo   - 前端: http://localhost
echo   - 后端API: http://localhost:8080
echo   - Swagger文档: http://localhost/swagger-ui.html
echo.
echo 常用命令：
echo   - 查看日志: docker compose logs -f
echo   - 停止服务: docker compose down
echo   - 重启服务: docker compose restart
echo   - 删除数据: docker compose down -v (谨慎使用)
echo.
pause
