<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import { useUserStore } from './store/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const isAdminPage = computed(() => route.path.startsWith('/admin'))
const navs = [
  { label: '首页', path: '/' },
  { label: '求购墙', path: '/wanted' },
  { label: '发布闲置', path: '/publish' },
  { label: '我的', path: '/me' }
]
function isActive(path: string) {
  return path === '/' ? route.path === '/' : route.path.startsWith(path)
}
async function onLogout() {
  await store.logout()
  ElMessageSuccess('已退出登录')
  router.push('/')
}
function ElMessageSuccess(msg: string) {
  import('element-plus').then(({ ElMessage }) => ElMessage.success(msg))
}
onMounted(() => {
  if (store.token) store.fetchMe()
})
</script>

<template>
  <el-config-provider :locale="zhCn">
  <div v-if="isAdminPage">
    <router-view />
  </div>
  <div v-else class="app-shell">
    <header class="topbar">
      <div class="topbar-inner">
        <router-link to="/" class="brand">
          <span class="brand-logo">安</span>
          <span>
            <b>安理易物</b>
            <small>安徽理工大学校园二手</small>
          </span>
        </router-link>
        <nav class="nav-links">
          <router-link v-for="n in navs" :key="n.path" :to="n.path" :class="{ active: isActive(n.path) }">
            {{ n.label }}
          </router-link>
        </nav>
        <div class="user-area">
          <template v-if="store.isLogin">
            <el-dropdown>
              <span class="user-chip">
                <span class="avatar">{{ (store.user?.username || 'U').slice(0, 1) }}</span>
                <span>{{ store.user?.username }}</span>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="router.push('/me')">个人中心</el-dropdown-item>
                  <el-dropdown-item v-if="store.isAdmin" @click="router.push('/admin/dashboard')">管理后台</el-dropdown-item>
                  <el-dropdown-item divided @click="onLogout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button type="primary" round @click="router.push('/login')">登录 / 注册</el-button>
          </template>
        </div>
      </div>
    </header>
    <main class="main-wrap">
      <router-view />
    </main>
    <footer class="footer">
      安理易物 · 安徽理工大学校园二手交易平台 · 基于 MIT 协议开源项目 Used-Trading-Platform2 二次开发
    </footer>
  </div>
  </el-config-provider>
</template>
