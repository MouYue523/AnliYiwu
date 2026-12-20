import { defineConfig, type Plugin } from 'vite'
import vue from '@vitejs/plugin-vue'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'

// 首页路由是动态加载的，默认要等入口 JS 执行完才去请求它依赖的 chunk 和 CSS，
// 在慢速隧道下会多等一轮往返；这里把首页相关 JS/CSS 提前写进 index.html 并行下载。
function preloadHomeRoute(): Plugin {
  return {
    name: 'preload-home-route',
    apply: 'build',
    transformIndexHtml: {
      order: 'post',
      handler(html, ctx) {
        const bundle = ctx.bundle as Record<string, any> | undefined
        if (!bundle) return html
        const chunks = Object.values(bundle).filter(c => c.type === 'chunk')
        const entry = chunks.find(c => c.isEntry)
        if (!entry) return html
        const targets = chunks.filter(c => c.name === 'Home' || c.name === 'GoodsCard')
        if (!targets.length) return html
        const seen = new Set<string>([entry.fileName])
        const jsFiles: string[] = []
        const cssFiles = new Set<string>()
        const queue: any[] = [...targets]
        while (queue.length) {
          const cur = queue.shift()
          if (seen.has(cur.fileName)) continue
          seen.add(cur.fileName)
          jsFiles.push(cur.fileName)
          for (const css of (cur.viteMetadata?.importedCss || []) as Set<string>) cssFiles.add(css)
          for (const imp of (cur.imports || []) as string[]) {
            const chunk = bundle[imp]
            if (chunk && chunk.type === 'chunk' && !seen.has(imp)) queue.push(chunk)
          }
        }
        const tags = [
          ...[...cssFiles].map(f => ({
            tag: 'link',
            attrs: { rel: 'stylesheet', crossorigin: '', href: '/' + f },
            injectTo: 'head' as const
          })),
          ...jsFiles.map(f => ({
            tag: 'link',
            attrs: { rel: 'modulepreload', crossorigin: '', href: '/' + f },
            injectTo: 'head' as const
          }))
        ]
        return { html, tags }
      }
    }
  }
}

export default defineConfig({
  plugins: [
    vue(),
    // 模板里的 el-* 组件按需自动引入，避免把 Element Plus 全量打进主包
    Components({ resolvers: [ElementPlusResolver({ importStyle: false })], dts: false }),
    preloadHomeRoute()
  ],
  server: {
    host: true,
    allowedHosts: true,
    port: 5173,
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: true },
      '/uploads': { target: 'http://localhost:8080', changeOrigin: true },
      '/seed': { target: 'http://localhost:8080', changeOrigin: true }
    }
  },
  preview: {
    host: true,
    allowedHosts: true,
    port: 4173,
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: true },
      '/uploads': { target: 'http://localhost:8080', changeOrigin: true },
      '/seed': { target: 'http://localhost:8080', changeOrigin: true }
    }
  }
})
