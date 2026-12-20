<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import { DataAnalysis, Goods, Warning, User, Picture } from '@element-plus/icons-vue'
import { useUserStore } from '../../store/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

async function logout() {
  await store.logout()
  router.push('/')
}
</script>

<template>
  <div class="admin-shell">
    <aside class="admin-side">
      <div class="admin-brand">
        <span class="brand-logo">安</span>
        <div>
          <b>安理易物</b>
          <small>管理后台</small>
        </div>
      </div>
      <el-menu :default-active="route.path" router class="admin-menu">
        <el-menu-item index="/admin/dashboard">
          <el-icon><DataAnalysis /></el-icon><span>数据概览</span>
        </el-menu-item>
        <el-menu-item index="/admin/goods">
          <el-icon><Goods /></el-icon><span>商品管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/reports">
          <el-icon><Warning /></el-icon><span>举报处理</span>
        </el-menu-item>
        <el-menu-item index="/admin/users">
          <el-icon><User /></el-icon><span>用户管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/carousel">
          <el-icon><Picture /></el-icon><span>轮播图管理</span>
        </el-menu-item>
      </el-menu>
      <div class="side-foot">
        <div class="side-user">
          <span class="avatar">{{ (store.user?.username || 'A').slice(0, 1) }}</span>
          <span>{{ store.user?.username }}</span>
        </div>
        <div class="side-btns">
          <el-button size="small" round @click="router.push('/')">返回前台</el-button>
          <el-button size="small" round @click="logout">退出</el-button>
        </div>
      </div>
    </aside>
    <main class="admin-main">
      <router-view />
    </main>
  </div>
</template>

<style scoped>
.admin-shell { display: flex; min-height: 100vh; background: #f4f6fb; }
.admin-side {
  width: 220px; flex-shrink: 0; background: #fff; border-right: 1px solid var(--border);
  display: flex; flex-direction: column; position: sticky; top: 0; height: 100vh;
}
.admin-brand { display: flex; align-items: center; gap: 10px; padding: 18px 18px 14px; }
.admin-brand b { display: block; font-size: 17px; }
.admin-brand small { color: var(--muted); font-size: 12px; }
.admin-menu { border-right: none; flex: 1; padding: 6px 10px; }
.admin-menu :deep(.el-menu-item) { border-radius: 10px; margin-bottom: 4px; height: 44px; }
.admin-menu :deep(.el-menu-item.is-active) { background: #eef3fe; color: var(--brand); font-weight: 700; }
.side-foot { padding: 12px 14px; border-top: 1px solid var(--border); }
.side-user { display: flex; align-items: center; gap: 8px; font-size: 13.5px; margin-bottom: 8px; }
.side-btns { display: flex; gap: 6px; flex-wrap: wrap; }
.admin-main { flex: 1; min-width: 0; padding: 24px 28px 40px; }
@media (max-width: 820px) {
  .admin-shell { flex-direction: column; }
  .admin-side { width: 100%; height: auto; position: static; flex-direction: row; align-items: center; overflow-x: auto; padding: 6px 8px; }
  .admin-brand { padding: 6px 8px; }
  .admin-brand div { display: none; }
  .admin-menu { display: flex; padding: 0; flex: 1; }
  .admin-menu :deep(.el-menu-item) { height: 40px; padding: 0 10px; margin: 0 2px; }
  .side-foot { border-top: none; padding: 4px; }
  .side-user { display: none; }
  .admin-main { padding: 16px 12px 32px; }
}
</style>
