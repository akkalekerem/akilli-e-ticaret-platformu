#!/usr/bin/env bash
# Kod metriklerini hesaplar: ./tools/kod-metrikleri/olc.sh [çıktı.csv]
# Önce derleme yapılmış olmalı (mvn compile). DIT için derlenmiş sınıflar kullanılır.
set -euo pipefail
cd "$(dirname "$0")/../.."
OUT="${1:-tools/kod-metrikleri/metrikler.csv}"
JP_VER=3.26.4
JP="$HOME/.m2/repository/com/github/javaparser/javaparser-core/$JP_VER/javaparser-core-$JP_VER.jar"
[ -f "$JP" ] || mvn -q dependency:get -Dartifact=com.github.javaparser:javaparser-core:$JP_VER
CP_FILE=$(mktemp)
(cd ecommerce-service && mvn -q dependency:build-classpath -Dmdep.outputFile="$CP_FILE")
java -cp "$JP" tools/kod-metrikleri/KodMetrikleri.java ecommerce-service/src/main/java \
     "ecommerce-service/target/classes:$(cat "$CP_FILE")" "$OUT"
rm -f "$CP_FILE"
