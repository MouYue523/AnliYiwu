<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../store/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const tab = ref<'login' | 'register'>('login')
const loading = ref(false)
const campuses = ['山南校区', '洞山校区']
const colleges = [
  '计算机科学与工程学院', '电气与信息工程学院', '机械工程学院', '材料科学与工程学院',
  '化学工程学院', '能源与安全学院', '土木建筑学院', '经济与管理学院', '医学院',
  '外国语学院', '数学与大数据学院', '空间信息与测绘工程学院', '力学与光电物理学院', '人文社会科学学院'
]

const loginForm = reactive({ account: '', password: '' })
const regForm = reactive({
  username: '', phone: '', password: '', confirm: '',
  campus: '山南校区', college: '', studentNo: '', realName: '', email: ''
})

async function doLogin() {
  if (!loginForm.account || !loginForm.password) return ElMessage.warning('请填写账号和密码')
  loading.value = true
  try {
    await store.login(loginForm.account, loginForm.password)
    ElMessage.success('登录成功')
    const redirect = (route.query.redirect as string) || '/'
    router.push(redirect)
  } finally {
    loading.value = false
  }
}
async function doRegister() {
  if (!regForm.username || !regForm.phone || !regForm.password) return ElMessage.warning('请填写昵称、手机号和密码')
  if (regForm.password.length < 6) return ElMessage.warning('密码至少 6 位')
  if (regForm.password !== regForm.confirm) return ElMessage.warning('两次输入的密码不一致')
  loading.value = true
  try {
    await store.register({
      username: regForm.username,
      phone: regForm.phone,
      password: regForm.password,
      campus: regForm.campus,
      college: regForm.college || undefined,
      studentNo: regForm.studentNo || undefined,
      realName: regForm.realName || undefined,
      email: regForm.email || undefined
    })
    ElMessage.success('注册成功，已自动登录')
    router.push((route.query.redirect as string) || '/')
  } finally {
    loading.value = false
  }
}
function fillDemo(account: string, password: string) {
  tab.value = 'login'
  loginForm.account = account
  loginForm.password = password
}
</script>

<template>
  <div class="auth-wrap">
    <div class="auth-card card">
      <div class="auth-brand">
        <span class="brand-logo">安</span>
        <div>
          <b>安理易物</b>
          <small>安徽理工大学校园二手交易平台</small>
        </div>
      </div>
      <el-tabs v-model="tab" stretch>
        <el-tab-pane label="登录" name="login">
          <el-form label-position="top" @submit.prevent="doLogin">
            <el-form-item label="账号（手机号或昵称）">
              <el-input v-model="loginForm.account" size="large" placeholder="请输入手机号或昵称" />
            </el-form-item>
            <el-form-item label="密码">
              <el-input v-model="loginForm.password" size="large" type="password" show-password placeholder="请输入密码" @keyup.enter="doLogin" />
            </el-form-item>
            <el-button type="primary" size="large" :loading="loading" style="width: 100%" @click="doLogin">登 录</el-button>
          </el-form>
          <div class="demo-tip">
            <div class="demo-title">演示账号（点击快速填充）</div>
            <div class="demo-btns">
              <el-button size="small" @click="fillDemo('13800138002', '123456')">买家 小理</el-button>
              <el-button size="small" @click="fillDemo('13800138001', '123456')">卖家 小安</el-button>
              <el-button size="small" @click="fillDemo('admin', 'admin123')">管理员 admin</el-button>
            </div>
          </div>
        </el-tab-pane>
        <el-tab-pane label="注册" name="register">
          <el-form label-position="top" @submit.prevent="doRegister">
            <div class="two-col">
              <el-form-item label="昵称 *">
                <el-input v-model="regForm.username" placeholder="如：小安" />
              </el-form-item>
              <el-form-item label="手机号 *">
                <el-input v-model="regForm.phone" placeholder="登录账号" />
              </el-form-item>
              <el-form-item label="密码 *">
                <el-input v-model="regForm.password" type="password" show-password placeholder="至少 6 位" />
              </el-form-item>
              <el-form-item label="确认密码 *">
                <el-input v-model="regForm.confirm" type="password" show-password placeholder="再输一次" />
              </el-form-item>
              <el-form-item label="所在校区">
                <el-select v-model="regForm.campus" style="width: 100%">
                  <el-option v-for="c in campuses" :key="c" :label="c" :value="c" />
                </el-select>
              </el-form-item>
              <el-form-item label="学院">
                <el-select v-model="regForm.college" clearable filterable style="width: 100%" placeholder="选择学院">
                  <el-option v-for="c in colleges" :key="c" :label="c" :value="c" />
                </el-select>
              </el-form-item>
              <el-form-item label="学号">
                <el-input v-model="regForm.studentNo" placeholder="用于学号认证" />
              </el-form-item>
              <el-form-item label="真实姓名">
                <el-input v-model="regForm.realName" placeholder="用于学号认证" />
              </el-form-item>
            </div>
            <div class="verify-hint">填写真实姓名 + 学院 + 学号后自动显示「已认证」标识（演示项目仅作展示，不做真实学籍校验）</div>
            <el-button type="primary" size="large" :loading="loading" style="width: 100%" @click="doRegister">注册并登录</el-button>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<style scoped>
.auth-wrap { display: flex; justify-content: center; padding: 18px 0 30px; }
.auth-card { width: 100%; max-width: 520px; padding: 28px 30px 30px; }
.auth-brand { display: flex; align-items: center; gap: 12px; margin-bottom: 14px; }
.auth-brand b { display: block; font-size: 21px; letter-spacing: 1px; }
.auth-brand small { color: var(--muted); font-size: 12.5px; }
.two-col { display: grid; grid-template-columns: 1fr 1fr; gap: 0 14px; }
.verify-hint { font-size: 12.5px; color: #7c5a12; background: #fffbeb; border: 1px solid #fde68a; padding: 8px 12px; border-radius: 8px; margin-bottom: 14px; line-height: 1.6; }
.demo-tip { margin-top: 16px; padding: 12px; border-radius: 10px; background: #f8fafc; border: 1px dashed #dbe2ec; }
.demo-title { font-size: 12.5px; color: var(--muted); margin-bottom: 8px; }
.demo-btns { display: flex; gap: 8px; flex-wrap: wrap; }
@media (max-width: 560px) { .two-col { grid-template-columns: 1fr; } .auth-card { padding: 22px 18px; } }
</style>
