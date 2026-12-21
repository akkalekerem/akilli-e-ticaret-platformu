@echo off
REM Akilli Carsi - tek komutla derle ve calistir (Windows).
REM Yapay zeka icin istege bagli: once  set GEMINI_API_KEY=anahtariniz  yazin.
chcp 65001 >nul
echo [1/3] Derleniyor (ilk seferde Maven indirilir, birkac dakika surebilir)...
call "%~dp0mvnw.cmd" -q -DskipTests package
if errorlevel 1 (
  echo Derleme basarisiz oldu.
  exit /b 1
)
echo [2/3] ecommerce-service baslatiliyor (port 8081)...
start "ecommerce-service" java -jar "%~dp0ecommerce-service\target\ecommerce-service-1.0.0.jar"
timeout /t 20 /nobreak >nul
echo [3/3] gateway baslatiliyor (port 8080)...
start "gateway" java -jar "%~dp0gateway\target\gateway-1.0.0.jar"
timeout /t 12 /nobreak >nul
start "" http://localhost:8080
echo Magaza acildi: http://localhost:8080  (Kapatmak icin acilan iki pencereyi kapatin.)
