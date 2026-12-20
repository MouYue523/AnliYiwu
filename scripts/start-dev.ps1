# 一键启动本地开发环境：MySQL -> Redis -> 后端 -> 前端
# 用法（在项目根目录）：powershell -ExecutionPolicy Bypass -File scripts\start-dev.ps1
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$tools = "D:\soft\anli-dev"

# 1. MySQL
if (-not (Get-Process mysqld -ErrorAction SilentlyContinue)) {
    Write-Host "[1/4] 启动 MySQL ..."
    $mysqld = "$tools\mysql\mysql-8.0.28-winx64\bin\mysqld.exe"
    Start-Process -FilePath $mysqld -ArgumentList "--defaults-file=$tools\mysql\my.ini" -WindowStyle Hidden
    Start-Sleep -Seconds 6
} else { Write-Host "[1/4] MySQL 已在运行" }

# 2. Redis
if (-not (Get-Process redis-server -ErrorAction SilentlyContinue)) {
    Write-Host "[2/4] 启动 Redis ..."
    $redis = "$tools\redis\redis-server.exe"
    Start-Process -FilePath $redis -ArgumentList "$tools\redis\redis.windows.conf" -WindowStyle Hidden
    Start-Sleep -Seconds 2
} else { Write-Host "[2/4] Redis 已在运行" }

# 3. 后端
$backendDir = Join-Path $root "backend"
$jar = Join-Path $backendDir "target\anli-yiwu-backend-1.0.0.jar"
$javaExe = "$tools\jdk17\jdk-17.0.21.1+2\bin\java.exe"
$mvnCmd = "$tools\maven\apache-maven-3.9.16\bin\mvn.cmd"
$port8080 = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue
if (-not $port8080) {
    if (-not (Test-Path $jar)) {
        Write-Host "[3/4] 未找到 jar，先执行 Maven 打包 ..."
        $env:JAVA_HOME = "$tools\jdk17\jdk-17.0.21.1+2"
        Push-Location $backendDir
        & $mvnCmd -B -ntp -DskipTests package
        Pop-Location
    }
    $logsDir = Join-Path $backendDir "logs"
    New-Item -ItemType Directory -Force -Path $logsDir | Out-Null
    Write-Host "[3/4] 启动后端 http://localhost:8080 ..."
    Start-Process -FilePath $javaExe -ArgumentList @("-Dfile.encoding=UTF-8", "-jar", $jar) -WorkingDirectory $backendDir -WindowStyle Hidden -RedirectStandardOutput (Join-Path $logsDir "backend.out.log") -RedirectStandardError (Join-Path $logsDir "backend.err.log")
    Start-Sleep -Seconds 8
} else {
    Write-Host "[3/4] 8080 端口已有服务在运行"
}

# 4. 前端
Write-Host "[4/4] 启动前端开发服务器 http://localhost:5173 ..."
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$root\frontend'; npm run dev"

Write-Host ""
Write-Host "启动完成："
Write-Host "  前台     http://localhost:5173"
Write-Host "  接口文档 http://localhost:8080/doc.html"
Write-Host "  管理员   admin / admin123"
Write-Host "  演示买家 13800138002 / 123456"
Write-Host "  演示卖家 13800138001 / 123456"
