<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { metaApi, wantedApi, type Category, type WantedVO } from '../api'
import { useUserStore } from '../store/user'

const router = useRouter()
const store = useUserStore()
const list = ref<WantedVO[]>([])
const total = ref(0)
const loading = ref(false)
const categories = ref<Category[]>([])
const campuses = ['', '山南校区', '洞山校区']
const query = reactive({ page: 1, size: 8, campus: '', keyword: '' })
const dialogVisible = ref(false)
const submitting = ref(false)
const form = reactive({
  title: '', description: '', categoryId: undefined as number | undefined,
  campus: '山南校区', budgetMin: undefined as number | undefined, budgetMax: undefined as number | undefined
})

async function load() {
  loading.value = true
  try {
    const r = await wantedApi.page({
      page: query.page, size: query.size,
      campus: query.campus || undefined, keyword: query.keyword || undefined
    })
    list.value = r.list
    total.value = r.total
  } finally {
    loading.value = false
  }
}
function pickCampus(c: string) {
  query.campus = c
  query.page = 1
  load()
}
function search() {
  query.page = 1
  load()
}
function openPublish() {
  if (!store.isLogin) {
    ElMessage.warning('请先登录')
    router.push({ path: '/login', query: { redirect: '/wanted' } })
    return
  }
  dialogVisible.value = true
}
async function submit() {
  if (!form.title.trim()) return ElMessage.warning('请填写求购标题')
  if (form.budgetMin && form.budgetMax && form.budgetMin > form.budgetMax) return ElMessage.warning('预算下限不能大于上限')
  submitting.value = true
  try {
    await wantedApi.create({
      title: form.title.trim(),
      description: form.description.trim() || undefined,
      categoryId: form.categoryId,
      campus: form.campus,
      budgetMin: form.budgetMin,
      budgetMax: form.budgetMax
    })
    dialogVisible.value = false
    form.title = ''
    form.description = ''
    form.budgetMin = undefined
    form.budgetMax = undefined
    ElMessage.success('求购发布成功')
    query.page = 1
    load()
  } finally {
    submitting.value = false
  }
}
function budgetText(w: WantedVO) {
  if (w.budgetMin && w.budgetMax) return `¥${Number(w.budgetMin).toFixed(0)} - ¥${Number(w.budgetMax).toFixed(0)}`
  if (w.budgetMax) return `¥${Number(w.budgetMax).toFixed(0)} 以内`
  if (w.budgetMin) return `¥${Number(w.budgetMin).toFixed(0)} 起`
  return '价格面议'
}
onMounted(async () => {
  categories.value = await metaApi.categories()
  load()
})
</script>

<template>
  <div>
    <div class="page-banner wanted-banner">
      <div>
        <h2>求购墙</h2>
        <p>想收什么直接发出来，让有闲置的同学主动来找你</p>
      </div>
      <el-button type="warning" size="large" round class="pub-btn" @click="openPublish">+ 发布求购</el-button>
    </div>

    <div class="filter-row">
      <div class="pills">
        <button v-for="c in campuses" :key="c" :class="['pill2', { on: query.campus === c }]" @click="pickCampus(c)">
          {{ c || '全部校区' }}
        </button>
      </div>
      <div class="search-box">
        <el-input v-model="query.keyword" placeholder="搜索求购，如：电动车、电路" clearable @keyup.enter="search" />
        <el-button type="primary" @click="search">搜索</el-button>
      </div>
    </div>

    <div v-loading="loading" class="wanted-list">
      <div v-for="w in list" :key="w.id" class="wanted-card card" @click="router.push(`/wanted/${w.id}`)">
        <div class="w-left">
          <div class="w-title">
            {{ w.title }}
            <span v-if="w.status === 'CLOSED'" class="tag gray">已结束</span>
            <span v-else class="tag green">求购中</span>
          </div>
          <div class="tags">
            <span class="tag blue">{{ w.campus }}</span>
            <span v-if="w.categoryName" class="tag">{{ w.categoryName }}</span>
            <span class="tag orange">预算 {{ budgetText(w) }}</span>
          </div>
          <p class="w-desc">{{ w.description || '发布者没有填写详细描述' }}</p>
          <div class="w-meta">
            <span class="avatar xs">{{ w.username.slice(0, 1) }}</span>
            <span>{{ w.username }}</span>
            <span v-if="w.userVerified" class="verified">✓ 已认证</span>
            <span class="dot">·</span>
            <span>{{ w.createdAt }}</span>
            <span class="dot">·</span>
            <span>💬 {{ w.replyCount }} 条应征</span>
          </div>
        </div>
        <div class="w-right">
          <el-button round type="primary" plain>查看 / 应征</el-button>
        </div>
      </div>
    </div>
    <div v-if="!loading && !list.length" class="card empty">
      <div class="big">📣</div>还没有求购信息，发布一条试试？
    </div>
    <div v-if="total > query.size" class="pager">
      <el-pagination
        background
        layout="prev, pager, next"
        :total="total"
        :page-size="query.size"
        :current-page="query.page"
        @current-change="(p: number) => { query.page = p; load() }"
      />
    </div>

    <el-dialog v-model="dialogVisible" title="发布求购" width="500px">
      <el-form label-position="top">
        <el-form-item label="求购标题 *">
          <el-input v-model="form.title" maxlength="50" show-word-limit placeholder="如：求购 二手《电路》邱关源 第五版" />
        </el-form-item>
        <div class="row2">
          <el-form-item label="分类">
            <el-select v-model="form.categoryId" clearable placeholder="选填" style="width: 100%">
              <el-option v-for="c in categories" :key="c.id" :label="`${c.icon} ${c.name}`" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="校区 *">
            <el-select v-model="form.campus" style="width: 100%">
              <el-option label="山南校区" value="山南校区" />
              <el-option label="洞山校区" value="洞山校区" />
            </el-select>
          </el-form-item>
          <el-form-item label="预算下限（元）">
            <el-input-number v-model="form.budgetMin" :min="0" :max="999999" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="预算上限（元）">
            <el-input-number v-model="form.budgetMax" :min="0" :max="999999" controls-position="right" style="width: 100%" />
          </el-form-item>
        </div>
        <el-form-item label="详细描述">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="1000" show-word-limit placeholder="对成色、版本、交易方式的要求" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.wanted-banner { display: flex; align-items: center; justify-content: space-between; gap: 16px; }
.pub-btn { position: relative; z-index: 1; font-weight: 700; }
.filter-row { display: flex; justify-content: space-between; align-items: center; gap: 12px; margin: 18px 0 14px; flex-wrap: wrap; }
.pills { display: flex; gap: 8px; flex-wrap: wrap; }
.pill2 {
  border: 1px solid var(--border); background: #fff; color: #4b5563; padding: 7px 14px;
  border-radius: 20px; font-size: 13.5px; cursor: pointer;
}
.pill2.on { background: #eef3fe; border-color: var(--brand); color: var(--brand); font-weight: 700; }
.search-box { display: flex; gap: 8px; width: 320px; max-width: 100%; }
.wanted-list { display: flex; flex-direction: column; gap: 12px; }
.wanted-card { padding: 18px 20px; display: flex; align-items: center; gap: 16px; cursor: pointer; transition: box-shadow 0.18s, transform 0.18s; }
.wanted-card:hover { box-shadow: 0 10px 22px rgba(37, 99, 235, 0.1); transform: translateY(-2px); }
.w-left { flex: 1; min-width: 0; }
.w-title { font-size: 16.5px; font-weight: 800; display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.w-desc { margin: 8px 0; color: #4b5563; font-size: 13.5px; line-height: 1.65; }
.w-meta { display: flex; align-items: center; gap: 7px; color: #9ca3af; font-size: 12.5px; flex-wrap: wrap; }
.avatar.xs { width: 22px; height: 22px; font-size: 11px; }
.verified { color: #059669; font-weight: 600; }
.dot { color: #d1d5db; }
.w-right { flex-shrink: 0; }
.pager { display: flex; justify-content: center; margin-top: 20px; }
.row2 { display: grid; grid-template-columns: 1fr 1fr; gap: 0 14px; }
@media (max-width: 680px) {
  .wanted-card { flex-direction: column; align-items: stretch; }
  .w-right { text-align: right; }
  .search-box { width: 100%; }
  .row2 { grid-template-columns: 1fr; }
}
</style>
