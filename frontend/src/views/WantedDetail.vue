<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { wantedApi, type WantedVO } from '../api'
import { useUserStore } from '../store/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const id = route.params.id as string
const wanted = ref<WantedVO | null>(null)
const loading = ref(true)
const submitting = ref(false)
const acceptId = ref<number | null>(null)
const replyForm = reactive({ content: '', offeredPrice: undefined as number | undefined })

const isOwner = computed(() => store.user?.id === wanted.value?.userId)
const canReply = computed(() => !!wanted.value && wanted.value.status === 'OPEN' && store.isLogin && !isOwner.value)

async function load() {
  loading.value = true
  try {
    wanted.value = await wantedApi.detail(id)
  } catch {
    router.replace('/wanted')
  } finally {
    loading.value = false
  }
}
function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}
async function submitReply() {
  if (!store.isLogin) return goLogin()
  if (!replyForm.content.trim()) return ElMessage.warning('请填写应征内容')
  submitting.value = true
  try {
    await wantedApi.reply(id, {
      content: replyForm.content.trim(),
      offeredPrice: replyForm.offeredPrice || undefined
    })
    replyForm.content = ''
    replyForm.offeredPrice = undefined
    ElMessage.success('应征成功，等待发布者查看')
    await load()
  } finally {
    submitting.value = false
  }
}
async function accept(replyId: number) {
  await ElMessageBox.confirm('接受这条应征后，求购将自动结束，其余应征会被自动拒绝。确定吗？', '接受应征', { type: 'warning' })
  acceptId.value = replyId
  try {
    await wantedApi.accept(replyId)
    ElMessage.success('已接受应征')
    await load()
  } finally {
    acceptId.value = null
  }
}
async function closeWanted() {
  if (!wanted.value) return
  await ElMessageBox.confirm('确定关闭这条求购吗？', '提示', { type: 'warning' })
  await wantedApi.close(wanted.value.id)
  ElMessage.success('已关闭求购')
  await load()
}
function budgetText() {
  const w = wanted.value
  if (!w) return ''
  if (w.budgetMin && w.budgetMax) return `¥${Number(w.budgetMin).toFixed(0)} - ¥${Number(w.budgetMax).toFixed(0)}`
  if (w.budgetMax) return `¥${Number(w.budgetMax).toFixed(0)} 以内`
  if (w.budgetMin) return `¥${Number(w.budgetMin).toFixed(0)} 起`
  return '价格面议'
}
onMounted(load)
</script>

<template>
  <div v-loading="loading" class="wd-wrap">
    <template v-if="wanted">
      <div class="card wd-card">
        <div class="wd-head">
          <div>
            <div class="tags" style="margin-bottom: 8px">
              <span v-if="wanted.status === 'OPEN'" class="tag green">求购中</span>
              <span v-else class="tag gray">已结束</span>
              <span class="tag blue">{{ wanted.campus }}</span>
              <span v-if="wanted.categoryName" class="tag">{{ wanted.categoryName }}</span>
            </div>
            <h1>{{ wanted.title }}</h1>
          </div>
          <div class="budget">
            <small>预算</small>
            <b>{{ budgetText() }}</b>
          </div>
        </div>
        <p class="wd-desc">{{ wanted.description || '发布者没有填写详细描述' }}</p>
        <div class="wd-foot">
          <div class="user-line">
            <span class="avatar sm">{{ wanted.username.slice(0, 1) }}</span>
            <b>{{ wanted.username }}</b>
            <span v-if="wanted.userVerified" class="verified">✓ 已认证</span>
            <span v-else class="muted">未认证</span>
            <span class="muted">· {{ wanted.createdAt }}</span>
          </div>
          <el-button v-if="isOwner && wanted.status === 'OPEN'" size="small" round @click="closeWanted">关闭求购</el-button>
        </div>
      </div>

      <div class="card panel">
        <h3>应征列表 <small>{{ wanted.replies?.length || 0 }}</small></h3>
        <div v-if="wanted.replies && wanted.replies.length" class="reply-list">
          <div v-for="r in wanted.replies" :key="r.id" class="reply-item">
            <span class="avatar sm">{{ r.username.slice(0, 1) }}</span>
            <div class="reply-main">
              <div class="reply-head">
                <b>{{ r.username }}</b>
                <span v-if="r.userVerified" class="verified">✓ 已认证</span>
                <span v-if="r.offeredPrice" class="offered">报价 ¥{{ Number(r.offeredPrice).toFixed(2) }}</span>
                <span v-if="r.status === 'ACCEPTED'" class="tag green">已采纳</span>
                <span v-else-if="r.status === 'REJECTED'" class="tag gray">未采纳</span>
                <span class="muted time">{{ r.createdAt }}</span>
              </div>
              <div class="reply-content">{{ r.content }}</div>
              <div v-if="isOwner && wanted.status === 'OPEN' && r.status === 'ACTIVE'" class="reply-actions">
                <el-button type="primary" size="small" round :loading="acceptId === r.id" @click="accept(r.id)">接受这条应征</el-button>
              </div>
            </div>
          </div>
        </div>
        <div v-else class="muted empty-line">还没有人应征，再等等看～</div>

        <div v-if="wanted.status === 'OPEN'" class="reply-form">
          <template v-if="canReply">
            <div class="form-title">我来应征</div>
            <el-input v-model="replyForm.content" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="描述一下你的闲置：成色、版本、交易地点等" />
            <div class="form-row">
              <el-input-number v-model="replyForm.offeredPrice" :min="0" :max="999999" :precision="2" controls-position="right" placeholder="报价（选填）" style="width: 220px" />
              <el-button type="primary" :loading="submitting" @click="submitReply">提交应征</el-button>
            </div>
          </template>
          <template v-else-if="!store.isLogin">
            <div class="muted">登录后即可应征这条求购 <el-button type="primary" link @click="goLogin">去登录</el-button></div>
          </template>
          <template v-else>
            <div class="muted">这是你自己发布的求购，等待其他同学来应征吧</div>
          </template>
        </div>
      </div>
    </template>
  </div>
</template>

<style scoped>
.wd-wrap { max-width: 860px; margin: 0 auto; }
.wd-card { padding: 24px 26px; }
.wd-head { display: flex; justify-content: space-between; gap: 20px; align-items: flex-start; }
.wd-head h1 { margin: 0; font-size: 22px; line-height: 1.4; }
.budget { text-align: right; flex-shrink: 0; }
.budget small { display: block; color: var(--muted); font-size: 12px; }
.budget b { font-size: 20px; color: #ef4444; }
.wd-desc { margin: 14px 0; color: #4b5563; font-size: 14.5px; line-height: 1.8; white-space: pre-wrap; }
.wd-foot { display: flex; justify-content: space-between; align-items: center; padding-top: 12px; border-top: 1px dashed #eef0f5; }
.user-line { display: flex; align-items: center; gap: 8px; font-size: 13px; flex-wrap: wrap; }
.avatar.sm { width: 28px; height: 28px; font-size: 12px; }
.verified { color: #059669; font-weight: 600; font-size: 12px; }
.panel { margin-top: 16px; padding: 20px 24px; }
.panel h3 { margin: 0 0 12px; font-size: 17px; }
.panel h3 small { color: var(--muted); font-weight: normal; }
.reply-item { display: flex; gap: 10px; padding: 12px 0; border-bottom: 1px dashed #eef0f5; }
.reply-main { flex: 1; min-width: 0; }
.reply-head { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; font-size: 13.5px; }
.offered { color: #ea580c; font-weight: 700; }
.time { margin-left: auto; font-size: 12px; }
.reply-content { margin-top: 5px; color: #374151; font-size: 14px; line-height: 1.7; white-space: pre-wrap; }
.reply-actions { margin-top: 8px; }
.empty-line { padding: 8px 0 14px; font-size: 13.5px; }
.reply-form { margin-top: 16px; padding-top: 14px; border-top: 1px solid #eef0f5; }
.form-title { font-weight: 700; margin-bottom: 8px; }
.form-row { display: flex; gap: 10px; margin-top: 10px; align-items: center; flex-wrap: wrap; }
@media (max-width: 640px) {
  .wd-card { padding: 16px; }
  .wd-head { flex-direction: column; }
  .budget { text-align: left; }
  .panel { padding: 16px 14px; }
}
</style>
