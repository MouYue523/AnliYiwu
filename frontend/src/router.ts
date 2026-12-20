import { createRouter, createWebHashHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from './store/user'

const routes = [
  { path: '/', component: () => import('./views/Home.vue') },
  { path: '/login', component: () => import('./views/Auth.vue') },
  { path: '/goods/:id', component: () => import('./views/GoodsDetail.vue') },
  { path: '/publish', component: () => import('./views/Publish.vue'), meta: { auth: true } },
  { path: '/wanted', component: () => import('./views/Wanted.vue') },
  { path: '/wanted/:id', component: () => import('./views/WantedDetail.vue') },
  { path: '/me', component: () => import('./views/Me.vue'), meta: { auth: true } },
  {
    path: '/admin',
    component: () => import('./views/admin/AdminLayout.vue'),
    meta: { auth: true, admin: true },
    children: [
      { path: '', redirect: '/admin/dashboard' },
      { path: 'dashboard', component: () => import('./views/admin/Dashboard.vue') },
      { path: 'goods', component: () => import('./views/admin/AdminGoods.vue') },
      { path: 'reports', component: () => import('./views/admin/AdminReports.vue') },
      { path: 'users', component: () => import('./views/admin/AdminUsers.vue') },
      { path: 'carousel', component: () => import('./views/admin/AdminCarousel.vue') }
    ]
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  const store = useUserStore()
  if (to.meta.auth && !store.isLogin) {
    ElMessage.warning('请先登录')
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.admin && !store.isAdmin) {
    ElMessage.error('需要管理员权限')
    return { path: '/' }
  }
  return true
})

export default router
