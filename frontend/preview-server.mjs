// 生产构建静态服务：gzip 压缩 + 静态资源缓存 + /api /uploads /seed 反向代理到 Spring Boot
// 用法：node preview-server.mjs（默认监听 4173，后端 http://localhost:8080）
import http from 'node:http'
import fs from 'node:fs'
import path from 'node:path'
import zlib from 'node:zlib'
import { fileURLToPath } from 'node:url'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const distDir = path.join(__dirname, 'dist')
const PORT = Number(process.env.PORT || 4173)
const BACKEND = process.env.BACKEND || 'http://localhost:8080'

const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.gif': 'image/gif',
  '.webp': 'image/webp',
  '.ico': 'image/x-icon',
  '.json': 'application/json; charset=utf-8',
  '.woff': 'font/woff',
  '.woff2': 'font/woff2',
  '.ttf': 'font/ttf'
}
const COMPRESSIBLE = new Set(['.html', '.js', '.css', '.svg', '.json'])
const compCache = new Map()

function statFile(filePath) {
  try {
    const stat = fs.statSync(filePath)
    return stat.isFile() ? stat : null
  } catch {
    return null
  }
}

function compressBuffer(filePath, mtimeMs, encoding) {
  const key = encoding + ':' + filePath + ':' + mtimeMs
  let buf = compCache.get(key)
  if (!buf) {
    const raw = fs.readFileSync(filePath)
    buf = encoding === 'br'
      ? zlib.brotliCompressSync(raw, { params: { [zlib.constants.BROTLI_PARAM_QUALITY]: 10 } })
      : zlib.gzipSync(raw, { level: 9 })
    compCache.set(key, buf)
  }
  return buf
}

function proxy(req, res) {
  const target = new URL(req.url, BACKEND)
  const proxyReq = http.request(
    target,
    { method: req.method, headers: { ...req.headers, host: target.host } },
    (proxyRes) => {
      res.writeHead(proxyRes.statusCode || 502, proxyRes.headers)
      proxyRes.pipe(res)
    }
  )
  proxyReq.on('error', () => {
    res.writeHead(502, { 'content-type': 'application/json; charset=utf-8' })
    res.end(JSON.stringify({ code: 502, message: '后端服务不可用' }))
  })
  req.pipe(proxyReq)
}

const server = http.createServer((req, res) => {
  const url = new URL(req.url, 'http://localhost')
  const pathname = decodeURIComponent(url.pathname)

  if (pathname.startsWith('/api/') || pathname.startsWith('/uploads/') || pathname.startsWith('/seed/')) {
    proxy(req, res)
    return
  }

  let filePath = path.join(distDir, pathname === '/' ? 'index.html' : pathname)
  if (!filePath.startsWith(distDir)) {
    res.writeHead(403)
    res.end()
    return
  }
  let stat = statFile(filePath)
  if (!stat) {
    filePath = path.join(distDir, 'index.html')
    stat = statFile(filePath)
  }
  if (!stat) {
    res.writeHead(404)
    res.end('Not Found')
    return
  }

  const ext = path.extname(filePath).toLowerCase()
  const type = MIME[ext] || 'application/octet-stream'
  const etag = '"' + stat.mtimeMs.toString(16) + '"'
  const cacheControl = ext === '.html'
    ? 'no-cache'
    : pathname.startsWith('/assets/')
      ? 'public, max-age=31536000, immutable'
      : 'public, max-age=86400'
  if (req.headers['if-none-match'] === etag) {
    res.writeHead(304, { etag })
    res.end()
    return
  }
  const ae = String(req.headers['accept-encoding'] || '')
  const encoding = !COMPRESSIBLE.has(ext) ? '' : ae.includes('br') ? 'br' : ae.includes('gzip') ? 'gzip' : ''
  if (encoding) {
    const body = compressBuffer(filePath, stat.mtimeMs, encoding)
    res.writeHead(200, {
      'content-type': type,
      'content-encoding': encoding,
      'content-length': body.length,
      'cache-control': cacheControl,
      vary: 'Accept-Encoding',
      etag
    })
    res.end(req.method === 'HEAD' ? undefined : body)
    return
  }
  res.writeHead(200, {
    'content-type': type,
    'content-length': stat.size,
    'cache-control': cacheControl,
    vary: 'Accept-Encoding',
    etag
  })
  if (req.method === 'HEAD') {
    res.end()
    return
  }
  fs.createReadStream(filePath).pipe(res)
})

server.listen(PORT, () => {
  console.log(`anli-yiwu web server ready: http://localhost:${PORT} (gzip, /api -> ${BACKEND})`)
})
