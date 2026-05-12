#!/bin/bash

set -e

echo "========================================="
echo "  智能刷题平台 - Docker 一键部署脚本"
echo "========================================="

if ! command -v docker &> /dev/null; then
    echo "错误: Docker 未安装，请先安装 Docker"
    exit 1
fi

if ! docker compose version &> /dev/null; then
    echo "错误: Docker Compose v2 不可用，请先安装或启用 Docker Compose 插件"
    exit 1
fi

echo ""
echo "步骤1: 构建并启动容器服务..."
docker compose up -d --build

echo ""
echo "步骤2: 等待服务启动..."
sleep 10

echo ""
echo "步骤3: 检查服务状态..."
docker compose ps

echo ""
echo "========================================="
echo "  部署完成！"
echo "========================================="
echo ""
echo "访问地址："
echo "  - 前端: http://localhost"
echo "  - 后端API: http://localhost:8080"
echo "  - Swagger文档: http://localhost/swagger-ui.html"
echo ""
echo "常用命令："
echo "  - 查看日志: docker compose logs -f"
echo "  - 停止服务: docker compose down"
echo "  - 重启服务: docker compose restart"
echo "  - 删除数据: docker compose down -v (谨慎使用)"
echo ""
