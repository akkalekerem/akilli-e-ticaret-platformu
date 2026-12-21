#!/usr/bin/env bash
# Akıllı Çarşı - tek komutla derle ve çalıştır (macOS / Linux).
# Yapay zekâ için isteğe bağlı: GEMINI_API_KEY=anahtarınız ./calistir.sh
set -euo pipefail
cd "$(dirname "$0")"
echo "[1/3] Derleniyor..."
./mvnw -q -DskipTests package
echo "[2/3] ecommerce-service başlatılıyor (port 8081)..."
java -jar ecommerce-service/target/ecommerce-service-1.0.0.jar > ecommerce-service.log 2>&1 &
SVC=$!
for i in $(seq 1 60); do curl -sf localhost:8081/api/products > /dev/null && break; sleep 1; done
echo "[3/3] gateway başlatılıyor (port 8080)..."
java -jar gateway/target/gateway-1.0.0.jar > gateway.log 2>&1 &
GW=$!
trap 'kill $SVC $GW 2>/dev/null' EXIT INT TERM
for i in $(seq 1 60); do curl -sf localhost:8080/ > /dev/null && break; sleep 1; done
echo "Mağaza hazır: http://localhost:8080  (Durdurmak için Ctrl+C)"
wait
