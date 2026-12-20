<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { authApi, goodsApi, orderApi, wantedApi, type GoodsVO, type OrderVO, type WantedVO } from '../api'
import { useUserStore } from '../store/user'
import GoodsCard from '../components/GoodsCard.vue'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const tab = ref((route.query.tab as string) || 'goods')
const loading = ref(false)
const myGoods = ref<GoodsVO[]>([])
const favorites = ref<GoodsVO[]>([])
const myWanted = ref<WantedVO[]>([])
const bought = ref<OrderVO[]>([])
const sold = ref<OrderVO[]>([])

const campuses = ['山南校区', '洞山校区']
const colleges = [
  '计算机科学与工程学院', '电气与信息工程学院', '机械工程学院', '材料科学与工程学院',
  '化学工程学院', '能源与安全学院', '土木建筑学院', '经济与管理学院', '医学院',
  '外国语学院', '数学与大数据学院', '空间信息与测绘工程学院', '力学与光电物理学院', '人文社会科学学院'
]
const editVisible = ref(false)
const saving = ref(false)
const editForm = reactive({ username: '', email: '', campus: '', college: '', studentNo: '', realName: '' })
const reviewVisible = ref(false)
const reviewForm = reactive({ rating: 5, content: '' })
const reviewOrder = ref<OrderVO | null>(null)

const profile = computed(() => store.user)
const statusMeta: Record<string, { text: string; cls: string }> = {
  PENDING_PAYMENT: { text: '待付款', cls: 'orange' },
  PAID: { text: '待发货', cls: 'blue' },
  SHIPPED: { text: '待收货', cls: 'purple' },
  COMPLETED: { text: '已完成', cls: 'green' },
  CANCELLED: { text: '已取消', cls: 'gray' }
}

async function loadTab() {
  loading.value = true
  try {
    if (tab.value === 'goods') myGoods.value = await authApi.myGoods()
    else if (tab.value === 'bought') bought.value = await orderApi.list('buyer')
    else if (tab.value === 'sold') sold.value = await orderApi.list('seller')
    else if (tab.value === 'favorites') favorites.value = await authApi.myFavorites()
    else if (tab.value === 'wanted') myWanted.value = await authApi.myWanted()
  } finally {
    loading.value = false
  }
}
watch(tab, (t) => {
  router.replace({ query: { ...route.query, tab: t } })
  loadTab()
})
function openEdit() {
  const u = store.user
  if (!u) return
  editForm.username = u.username || ''
  editForm.email = u.email || ''
  editForm.campus = u.campus || ''
  editForm.college = u.college || ''
  editForm.studentNo = u.studentNo || ''
  editForm.realName = u.realName || ''
  editVisible.value = true
}
async function saveProfile() {
  if (!editForm.username.trim()) return ElMessage.warning('昵称不能为空')
  saving.value = true
  try {
    const u = await authApi.updateMe({
      username: editForm.username.trim(),
      email: editForm.email || undefined,
      campus: editForm.campus || undefined,
      college: editForm.college || undefined,
      studentNo: editForm.studentNo || undefined,
      realName: editForm.realName || undefined
    })
    store.user = u
    localStorage.setItem('anli_user', JSON.stringify(u))
    editVisible.value = false
    ElMessage.success(u.verified ? '保存成功，已完成学号认证' : '保存成功')
  } finally {
    saving.value = false
  }
}
async function offShelf(g: GoodsVO) {
  await ElMessageBox.confirm(`确定下架「${g.title}」吗？`, '提示', { type: 'warning' })
  await goodsApi.remove(g.id)
  ElMessage.success('已下架')
  loadTab()
}
async function unfavorite(g: GoodsVO) {
  await goodsApi.unfavorite(g.id)
  ElMessage.success('已取消收藏')
  loadTab()
}
async function pay(o: OrderVO) {
  await orderApi.pay(o.id)
  ElMessage.success('支付成功（模拟支付）')
  loadTab()
}
async function ship(o: OrderVO) {
  await orderApi.ship(o.id)
  ElMessage.success('已发货，等待买家确认收货')
  loadTab()
}
async function confirm(o: OrderVO) {
  await ElMessageBox.confirm('确认已经收到商品了吗？确认后订单完成，款项将结算给卖家。', '确认收货', { type: 'warning' })
  await orderApi.confirm(o.id)
  ElMessage.success('已确认收货，快去评价一下吧')
  loadTab()
}
async function cancel(o: OrderVO) {
  await ElMessageBox.confirm('确定取消该订单吗？取消后商品会重新上架。', '取消订单', { type: 'warning' })
  await orderApi.cancel(o.id)
  ElMessage.success('订单已取消')
  loadTab()
}
function openReview(o: OrderVO) {
  reviewOrder.value = o
  reviewForm.rating = 5
  reviewForm.content = ''
  reviewVisible.value = true
}
async function submitReview() {
  if (!reviewOrder.value) return
  saving.value = true
  try {
    await orderApi.review(reviewOrder.value.id, { rating: reviewForm.rating, content: reviewForm.content || undefined })
    reviewVisible.value = false
    ElMessage.success('评价成功，感谢你的反馈')
    loadTab()
  } finally {
    saving.value = false
  }
}
async function closeWanted(w: WantedVO) {
  await ElMessageBox.confirm('确定关闭这条求购吗？', '提示', { type: 'warning' })
  await wantedApi.close(w.id)
  ElMessage.success('已关闭')
  loadTab()
}
onMounted(async () => {
  await store.fetchMe()
  loadTab()
})
</script>

<template>
  <div class="me-wrap">
    <div class="card profile">
      <span class="avatar big">{{ (profile?.username || 'U').slice(0, 1) }}</span>
      <div class="p-info">
        <div class="p-name">
          {{ profile?.username }}
          <span v-if="profile?.verified" class="tag green">✓ 学号已认证</span>
          <span v-else class="tag gray">未认证</span>
          <span v-if="profile?.role === 'ADMIN'" class="tag purple">管理员</span>
        </div>
        <div class="p-meta">
          <span>📱 {{ profile?.phone }}</span>
          <span v-if="profile?.campus">🏫 {{ profile.campus }}</span>
          <span v-if="profile?.college">🎓 {{ profile.college }}</span>
          <span v-if="profile?.studentNo">🪪 {{ profile.studentNo }}</span>
          <span>⭐ 信用分 {{ profile?.creditScore ?? 100 }}</span>
        </div>
        <div v-if="!profile?.verified" class="verify-tip">
          完善「真实姓名 + 学院 + 学号」即可获得已认证标识，让同学更放心地和你交易
        </div>
      </div>
      <div class="p-actions">
        <el-button round @click="openEdit">编辑资料</el-button>
        <el-button v-if="profile?.role === 'ADMIN'" type="primary" round @click="router.push('/admin/dashboard')">管理后台</el-button>
      </div>
    </div>

    <div class="card tabs-card">
      <el-tabs v-model="tab">
        <el-tab-pane label="我发布的" name="goods">
          <div v-loading="loading">
            <div v-if="myGoods.length" class="grid">
              <div v-for="g in myGoods" :key="g.id" class="col-item">
                <GoodsCard :goods="g" />
                <div class="item-actions">
                  <el-button size="small" round @click="router.push({ path: '/publish', query: { id: g.id } })">编辑</el-button>
                  <el-button v-if="g.status !== 'OFF_SHELF' && g.status !== 'SOLD'" size="small" round type="danger" plain @click="offShelf(g)">下架</el-button>
                </div>
              </div>
            </div>
            <div v-else class="empty"><div class="big">📦</div>还没有发布过闲置，<el-button type="primary" link @click="router.push('/publish')">去发布第一件</el-button></div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="我买到的" name="bought">
          <div v-loading="loading">
            <div v-if="bought.length" class="order-list">
              <div v-for="o in bought" :key="o.id" class="order-item">
                <div class="o-head">
                  <span class="o-no">订单号 {{ o.orderNo }}</span>
                  <span :class="['tag', statusMeta[o.status]?.cls]">{{ statusMeta[o.status]?.text || o.status }}</span>
                </div>
                <div class="o-body">
                  <img v-if="o.goodsCover" :src="o.goodsCover" class="o-cover" @click="router.push(`/goods/${o.goodsId}`)" />
                  <div class="o-main">
                    <div class="o-title" @click="router.push(`/goods/${o.goodsId}`)">{{ o.goodsTitle }}</div>
                    <div class="o-meta">
                      <span>卖家：{{ o.sellerName }}</span>
                      <span>自提点：{{ o.pickupLocation }}</span>
                      <span v-if="o.remark">备注：{{ o.remark }}</span>
                      <span>{{ o.createdAt }}</span>
                    </div>
                  </div>
                  <div class="o-amount price"><span class="yen">¥</span>{{ Number(o.amount).toFixed(2) }}</div>
                </div>
                <div v-if="o.status === 'PENDING_PAYMENT' || o.status === 'SHIPPED' || (o.status === 'COMPLETED' && !o.reviewed) || o.status === 'PAID'" class="o-actions">
                  <el-button v-if="o.status === 'PENDING_PAYMENT'" type="primary" size="small" round @click="pay(o)">去支付</el-button>
                  <el-button v-if="o.status === 'SHIPPED'" type="primary" size="small" round @click="confirm(o)">确认收货</el-button>
                  <el-button v-if="o.status === 'COMPLETED' && !o.reviewed" type="warning" size="small" round @click="openReview(o)">去评价</el-button>
                  <span v-if="o.status === 'COMPLETED' && o.reviewed" class="muted">已评价</span>
                  <span v-if="o.status === 'PAID'" class="muted">等待卖家发货</span>
                  <el-button v-if="o.status === 'PENDING_PAYMENT' || o.status === 'PAID'" size="small" round @click="cancel(o)">取消订单</el-button>
                </div>
              </div>
            </div>
            <div v-else class="empty"><div class="big">🧾</div>还没有买到的订单，去首页逛逛吧</div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="我卖出的" name="sold">
          <div v-loading="loading">
            <div v-if="sold.length" class="order-list">
              <div v-for="o in sold" :key="o.id" class="order-item">
                <div class="o-head">
                  <span class="o-no">订单号 {{ o.orderNo }}</span>
                  <span :class="['tag', statusMeta[o.status]?.cls]">{{ statusMeta[o.status]?.text || o.status }}</span>
                </div>
                <div class="o-body">
                  <img v-if="o.goodsCover" :src="o.goodsCover" class="o-cover" @click="router.push(`/goods/${o.goodsId}`)" />
                  <div class="o-main">
                    <div class="o-title">{{ o.goodsTitle }}</div>
                    <div class="o-meta">
                      <span>买家：{{ o.buyerName }}</span>
                      <span>自提点：{{ o.pickupLocation }}</span>
                      <span v-if="o.remark">买家留言：{{ o.remark }}</span>
                      <span>{{ o.createdAt }}</span>
                    </div>
                  </div>
                  <div class="o-amount price"><span class="yen">¥</span>{{ Number(o.amount).toFixed(2) }}</div>
                </div>
                <div v-if="o.status === 'PAID' || o.status === 'PENDING_PAYMENT'" class="o-actions">
                  <el-button v-if="o.status === 'PAID'" type="primary" size="small" round @click="ship(o)">立即发货</el-button>
                  <el-button size="small" round @click="cancel(o)">取消订单</el-button>
                </div>
              </div>
            </div>
            <div v-else class="empty"><div class="big">💼</div>还没有卖出记录，发布闲置等待同学下单吧</div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="我的收藏" name="favorites">
          <div v-loading="loading">
            <div v-if="favorites.length" class="grid">
              <div v-for="g in favorites" :key="g.id" class="col-item">
                <GoodsCard :goods="g" />
                <div class="item-actions">
                  <el-button size="small" round type="warning" plain @click="unfavorite(g)">取消收藏</el-button>
                </div>
              </div>
            </div>
            <div v-else class="empty"><div class="big">♡</div>还没有收藏任何闲置</div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="我的求购" name="wanted">
          <div v-loading="loading">
            <div v-if="myWanted.length" class="wanted-mini-list">
              <div v-for="w in myWanted" :key="w.id" class="wanted-mini">
                <div class="wm-main" @click="router.push(`/wanted/${w.id}`)">
                  <div class="wm-title">{{ w.title }} <span :class="['tag', w.status === 'OPEN' ? 'green' : 'gray']">{{ w.status === 'OPEN' ? '求购中' : '已结束' }}</span></div>
                  <div class="wm-meta">
                    <span>{{ w.campus }}</span>
                    <span v-if="w.budgetMin || w.budgetMax">预算 ¥{{ w.budgetMin || 0 }} - ¥{{ w.budgetMax || '不限' }}</span>
                    <span>💬 {{ w.replyCount }} 条应征</span>
                    <span>{{ w.createdAt }}</span>
                  </div>
                </div>
                <div class="wm-actions">
                  <el-button size="small" round @click="router.push(`/wanted/${w.id}`)">查看</el-button>
                  <el-button v-if="w.status === 'OPEN'" size="small" round @click="closeWanted(w)">关闭</el-button>
                </div>
              </div>
            </div>
            <div v-else class="empty"><div class="big">📣</div>还没有发布求购，<el-button type="primary" link @click="router.push('/wanted')">去求购墙看看</el-button></div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="editVisible" title="编辑资料" width="480px">
      <el-form label-position="top">
        <div class="row2">
          <el-form-item label="昵称 *">
            <el-input v-model="editForm.username" maxlength="20" />
          </el-form-item>
          <el-form-item label="邮箱">
            <el-input v-model="editForm.email" placeholder="选填" />
          </el-form-item>
          <el-form-item label="所在校区">
            <el-select v-model="editForm.campus" clearable style="width: 100%">
              <el-option v-for="c in campuses" :key="c" :label="c" :value="c" />
            </el-select>
          </el-form-item>
          <el-form-item label="学院">
            <el-select v-model="editForm.college" clearable filterable style="width: 100%">
              <el-option v-for="c in colleges" :key="c" :label="c" :value="c" />
            </el-select>
          </el-form-item>
          <el-form-item label="学号">
            <el-input v-model="editForm.studentNo" maxlength="32" placeholder="用于学号认证" />
          </el-form-item>
          <el-form-item label="真实姓名">
            <el-input v-model="editForm.realName" maxlength="32" placeholder="用于学号认证" />
          </el-form-item>
        </div>
        <div class="muted" style="font-size: 12.5px">真实姓名、学院、学号三项齐全后自动完成学号认证（演示项目仅作展示）</div>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveProfile">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="reviewVisible" title="评价这笔交易" width="440px">
      <div class="review-target">商品：{{ reviewOrder?.goodsTitle }} · 卖家：{{ reviewOrder?.sellerName }}</div>
      <el-form label-position="top">
        <el-form-item label="评分">
          <el-rate v-model="reviewForm.rating" show-text :texts="['很差', '较差', '一般', '满意', '非常满意']" />
        </el-form-item>
        <el-form-item label="评价内容">
          <el-input v-model="reviewForm.content" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="说说商品成色和交易体验吧" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitReview">提交评价</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.me-wrap { max-width: 1040px; margin: 0 auto; }
.profile { display: flex; align-items: center; gap: 18px; padding: 22px 24px; }
.avatar.big { width: 62px; height: 62px; font-size: 26px; }
.p-info { flex: 1; min-width: 0; }
.p-name { font-size: 19px; font-weight: 800; display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.p-meta { display: flex; gap: 14px; flex-wrap: wrap; color: var(--muted); font-size: 13px; margin-top: 7px; }
.verify-tip { margin-top: 8px; font-size: 12.5px; color: #7c5a12; background: #fffbeb; border: 1px solid #fde68a; padding: 6px 10px; border-radius: 8px; display: inline-block; }
.p-actions { display: flex; gap: 8px; flex-shrink: 0; }
.tabs-card { margin-top: 16px; padding: 8px 22px 22px; }
.grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 16px; }
.col-item { display: flex; flex-direction: column; gap: 8px; }
.item-actions { display: flex; gap: 8px; }
.order-list { display: flex; flex-direction: column; gap: 12px; }
.order-item { border: 1px solid var(--border); border-radius: 12px; padding: 12px 16px; }
.o-head { display: flex; justify-content: space-between; align-items: center; padding-bottom: 8px; border-bottom: 1px dashed #eef0f5; }
.o-no { color: #9ca3af; font-size: 12.5px; }
.o-body { display: flex; gap: 12px; align-items: center; padding: 12px 0; }
.o-cover { width: 68px; height: 68px; object-fit: cover; border-radius: 10px; cursor: pointer; flex-shrink: 0; }
.o-main { flex: 1; min-width: 0; }
.o-title { font-weight: 700; font-size: 14.5px; cursor: pointer; margin-bottom: 5px; }
.o-meta { display: flex; gap: 14px; flex-wrap: wrap; color: var(--muted); font-size: 12.5px; }
.o-amount { font-size: 18px; flex-shrink: 0; }
.o-actions { display: flex; justify-content: flex-end; align-items: center; gap: 8px; }
.wanted-mini-list { display: flex; flex-direction: column; gap: 10px; }
.wanted-mini { display: flex; justify-content: space-between; align-items: center; gap: 12px; border: 1px solid var(--border); border-radius: 12px; padding: 12px 16px; }
.wm-main { cursor: pointer; min-width: 0; }
.wm-title { font-weight: 700; font-size: 14.5px; display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.wm-meta { display: flex; gap: 12px; flex-wrap: wrap; color: var(--muted); font-size: 12.5px; margin-top: 5px; }
.wm-actions { display: flex; gap: 6px; flex-shrink: 0; }
.row2 { display: grid; grid-template-columns: 1fr 1fr; gap: 0 14px; }
.review-target { font-size: 13px; color: var(--muted); margin-bottom: 12px; }
@media (max-width: 900px) { .grid { grid-template-columns: repeat(3, minmax(0, 1fr)); } }
@media (max-width: 680px) {
  .grid { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }
  .profile { flex-wrap: wrap; padding: 16px; }
  .tabs-card { padding: 4px 12px 16px; }
  .row2 { grid-template-columns: 1fr; }
  .wanted-mini { flex-direction: column; align-items: flex-start; }
}
</style>
