#!/bin/bash
# scripts/start-all.sh

set -e

echo "=== Building all modules ==="
export JAVA_HOME=/Users/zhihaosong/Library/Java/JavaVirtualMachines/openjdk-23.0.1/Contents/Home
export PATH=$JAVA_HOME/bin:$PATH
mvn clean package -DskipTests

echo ""
echo "=== Starting services ==="

echo "Starting Recall Service (8081)..."
java -jar rec-recall/target/rec-recall-1.0.0-SNAPSHOT.jar &
sleep 3

echo "Starting Prerank Service (8082)..."
java -jar rec-prerank/target/rec-prerank-1.0.0-SNAPSHOT.jar &
sleep 3

echo "Starting Rank Service (8083)..."
java -jar rec-rank/target/rec-rank-1.0.0-SNAPSHOT.jar &
sleep 3

echo "Starting Rerank Service (8084)..."
java -jar rec-rerank/target/rec-rerank-1.0.0-SNAPSHOT.jar &
sleep 3

echo "Starting Mix Service (8085)..."
java -jar rec-mix/target/rec-mix-1.0.0-SNAPSHOT.jar &
sleep 3

echo "Starting Gateway Service (8080)..."
java -jar rec-gateway/target/rec-gateway-1.0.0-SNAPSHOT.jar &
sleep 5

echo ""
echo "=== All services started! ==="
echo "Gateway: http://localhost:8080/api/recommend"
echo "Health:  http://localhost:8080/api/recommend/health"
