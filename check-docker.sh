#!/bin/bash

# Docker Compose 서비스 상태 확인 스크립트

echo "🐳 Docker Compose 서비스 상태 확인"
echo "========================================="
echo ""

# Docker Compose가 실행 중인지 확인
if ! docker info > /dev/null 2>&1; then
    echo "❌ Docker가 실행되고 있지 않습니다."
    echo "   Docker Desktop을 시작해주세요."
    exit 1
fi

echo "✅ Docker가 실행 중입니다."
echo ""

# 컨테이너 상태 확인
echo "📦 컨테이너 상태:"
echo "-----------------"
docker-compose ps
echo ""

# 각 서비스별 Health Check
echo "🏥 Health Check:"
echo "-----------------"

services=("member-mysql" "coupon-mysql" "kafka" "kafka-ui")

for service in "${services[@]}"; do
    if docker ps --filter "name=$service" --filter "status=running" | grep -q "$service"; then
        health=$(docker inspect --format='{{.State.Health.Status}}' $service 2>/dev/null || echo "no-health-check")
        if [ "$health" = "healthy" ]; then
            echo "✅ $service: healthy"
        elif [ "$health" = "unhealthy" ]; then
            echo "❌ $service: unhealthy"
        elif [ "$health" = "starting" ]; then
            echo "⏳ $service: starting..."
        else
            echo "✅ $service: running (no health check)"
        fi
    else
        echo "❌ $service: not running"
    fi
done
echo ""

# 포트 확인
echo "🔌 포트 바인딩:"
echo "-----------------"
echo "Member MySQL:  localhost:3306"
echo "Coupon MySQL:  localhost:3307"
echo "Kafka:         localhost:9092"
echo "Kafka UI:      http://localhost:8080"
echo ""

# Kafka Topic 확인 (Kafka가 실행 중이면)
if docker ps --filter "name=kafka" --filter "status=running" | grep -q "kafka"; then
    echo "📋 Kafka Topics:"
    echo "-----------------"
    docker exec -it kafka kafka-topics.sh --bootstrap-server localhost:9092 --list 2>/dev/null || echo "Kafka가 아직 준비되지 않았습니다."
    echo ""
fi

# 볼륨 확인
echo "💾 데이터 볼륨:"
echo "-----------------"
docker volume ls | grep kafka-study
echo ""

# 네트워크 확인
echo "🌐 네트워크:"
echo "-----------------"
docker network ls | grep kafka
echo ""

echo "========================================="
echo "✨ 상태 확인 완료!"
echo ""
echo "💡 유용한 명령어:"
echo "   docker-compose logs -f          # 전체 로그 보기"
echo "   docker-compose restart <service> # 서비스 재시작"
echo "   docker-compose down -v          # 완전 삭제"
echo ""

