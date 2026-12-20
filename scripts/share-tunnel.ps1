# 临时公网分享：把本机生产预览（4173，Brotli/gzip 压缩）通过 tunnelmole 免费隧道映射为 HTTPS 链接
# 前提：已执行 start-dev.ps1（MySQL / Redis / 后端已启动），或至少后端 8080 在运行
# 用法（在项目根目录）：powershell -ExecutionPolicy Bypass -File scripts\share-tunnel.ps1
# 保持本窗口不要关闭；关闭窗口或 Ctrl+C 即断开分享，下次启动会得到新链接
# 说明：之前用的 serveo 匿名隧道只有 10 分钟有效期且带警告页，已改用 tunnelmole（免注册、无警告页）
$root = Split-Path -Parent $PSScriptRoot
$fe = Join-Path $root "frontend"
$port4173 = Get-NetTCPConnection -LocalPort 4173 -State Listen -ErrorAction SilentlyContinue
if (-not $port4173) {
    Write-Host "启动生产构建预览服务（4173）..."
    if (-not (Test-Path (Join-Path $fe "dist\index.html"))) {
        Push-Location $fe
        npm run build
        Pop-Location
    }
    Start-Process -FilePath "node" -ArgumentList "preview-server.mjs" -WorkingDirectory $fe -WindowStyle Hidden
    Start-Sleep -Seconds 2
}
Write-Host "正在建立公网隧道，请保持本窗口打开（关闭窗口或 Ctrl+C 即断开分享）..."
$env:npm_config_registry = "https://registry.npmmirror.com"
npx --yes tunnelmole 4173
