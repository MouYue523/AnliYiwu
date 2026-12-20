<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { goodsApi, orderApi, type CommentVO, type GoodsVO, type ReviewVO } from '../api'
import { useUserStore } from '../store/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const id = route.params.id as string
const goods = ref<GoodsVO | null>(null)
const comments = ref<CommentVO[]>([])
const reviews = ref<ReviewVO[]>([])
const loading = ref(true)
const activeImage = ref(0)
const commentText = ref('')
const buyVisible = ref(false)
const reportVisible = ref(false)
const submitting = ref(false)
const buyForm = reactive({ pickupLocation: '', remark: '' })
const reportForm = reactive({ reason: '虚假信息', detail: '' })
const reasons = ['虚假信息', '违禁物品', '价格欺诈', '广告引流', '其他']

const isOwner = computed(() => store.user?.id === goods.value?.sellerId)
const canBuy = computed(() => !!goods.value && goods.value.status === 'ON_SALE' && goods.value.stock > 0 && !isOwner.value)
const statusText = computed(() => {
  const map: Record<string, string> = { ON_SALE: '在售', RESERVED: '交易中', SOLD: '已售出', OFF_SHELF: '已下架', BLOCKED: '已封禁' }
  return goods.value ? map[goods.value.status] || goods.value.status : ''
})

async function load() {
  loading.value = true
  try {
    goods.value = await goodsApi.detail(id)
    const [c, r] = await Promise.all([goodsApi.comments(id), goodsApi.reviews(id)])
    comments.value = c
    reviews.value = r
  } catch {
    router.replace('/')
  } finally {
    loading.value = false
  }
}
function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}
async function toggleFavorite() {
  if (!store.isLogin) return goLogin()
  if (!goods.value) return
  if (goods.value.favorited) {
    await goodsApi.unfavorite(goods.value.id)
    goods.value.favorited = false
    goods.value.favoriteCount = Math.max(0, goods.value.favoriteCount - 1)
    ElMessage.success('已取消收藏')
  } else {
    await goodsApi.favorite(goods.value.id)
    goods.value.favorited = true
    goods.value.favoriteCount += 1
    ElMessage.success('收藏成功')
  }
}
function openBuy() {
  if (!store.isLogin) return goLogin()
  buyVisible.value = true
}
function openReport() {
  if (!store.isLogin) return goLogin()
  reportVisible.value = true
}
async function submitBuy() {
  if (!goods.value) return
  if (!buyForm.pickupLocation.trim()) return ElMessage.warning('请填写自提地点')
  submitting.value = true
  try {
    await orderApi.create({ goodsId: goods.value.id, pickupLocation: buyForm.pickupLocation, remark: buyForm.remark })
    buyVisible.value = false
    ElMessage.success('下单成功，请到「我的 - 我买到的」完成支付')
    router.push({ path: '/me', query: { tab: 'bought' } })
  } finally {
    submitting.value = false
  }
}
async function submitReport() {
  if (!goods.value) return
  submitting.value = true
  try {
    await goodsApi.report(goods.value.id, reportForm)
    reportVisible.value = false
    reportForm.detail = ''
    ElMessage.success('举报已提交，管理员会尽快处理')
  } finally {
    submitting.value = false
  }
}
async function submitComment() {
  if (!store.isLogin) return goLogin()
  if (!commentText.value.trim()) return ElMessage.warning('请输入留言内容')
  const c = await goodsApi.addComment(id, commentText.value.trim())
  comments.value.push(c)
  commentText.value = ''
  ElMessage.success('留言成功')
}
async function offShelf() {
  if (!goods.value) return
  await ElMessageBox.confirm('确定下架这件闲置吗？', '提示', { type: 'warning' })
  await goodsApi.remove(goods.value.id)
  ElMessage.success('已下架')
  router.push({ path: '/me', query: { tab: 'goods' } })
}
onMounted(load)
</script>

<template>
  <div v-loading="loading">
    <template v-if="goods">
      <div class="detail card">
        <div class="gallery">
          <div class="main-img">
            <img v-if="goods.images?.length" :src="goods.images[activeImage]" :alt="goods.title" />
            <span v-else class="fallback">🛍️</span>
          </div>
          <div v-if="goods.images && goods.images.length > 1" class="thumbs">
            <img
              v-for="(img, idx) in goods.images"
              :key="idx"
              :src="img"
              :class="{ on: activeImage === idx }"
              @click="activeImage = idx"
            />
          </div>
        </div>

        <div class="info">
          <div class="tags">
            <span class="tag blue">{{ goods.campus }}</span>
            <span class="tag">{{ goods.categoryName }}</span>
            <span class="tag purple">{{ goods.conditionLevel }}</span>
            <span :class="['tag', goods.status === 'ON_SALE' ? 'green' : 'gray']">{{ statusText }}</span>
          </div>
          <h1>{{ goods.title }}</h1>
          <div class="price-line">
            <span class="price big"><span class="yen">¥</span>{{ Number(goods.price).toFixed(2) }}</span>
            <span v-if="goods.originalPrice" class="origin">原价 ¥{{ Number(goods.originalPrice).toFixed(2) }}</span>
          </div>
          <div class="meta-row">
            <span>👁 {{ goods.viewCount }} 次浏览</span>
            <span>♥ {{ goods.favoriteCount }} 人收藏</span>
            <span>发布于 {{ goods.createdAt }}</span>
          </div>
          <p class="desc">{{ goods.description || '卖家很懒，什么都没写～' }}</p>

          <div class="seller-box">
            <span class="avatar">{{ goods.sellerName.slice(0, 1) }}</span>
            <div class="seller-meta">
              <b>{{ goods.sellerName }}
                <span v-if="goods.sellerVerified" class="verified">✓ 已认证</span>
                <span v-else class="unverified">未认证</span>
              </b>
              <small>信用分 {{ goods.sellerCredit }} · 卖家</small>
            </div>
            <div class="seller-right">库存 {{ goods.stock }}</div>
          </div>

          <div class="actions">
            <el-button size="large" round :type="goods.favorited ? 'warning' : 'default'" @click="toggleFavorite">
              {{ goods.favorited ? '♥ 已收藏' : '♡ 收藏' }}
            </el-button>
            <el-button v-if="canBuy" type="primary" size="large" round class="buy-btn" @click="openBuy">立即购买</el-button>
            <el-button v-else-if="isOwner" type="primary" size="large" round @click="router.push({ path: '/publish', query: { id: goods.id } })">编辑闲置</el-button>
            <el-button v-else-if="goods.status !== 'ON_SALE'" size="large" round disabled>商品不可购买</el-button>
            <el-button v-if="isOwner && goods.status !== 'OFF_SHELF' && goods.status !== 'SOLD'" size="large" round @click="offShelf">下架</el-button>
          </div>
          <div class="report-line">
            <span @click="openReport">⚠ 发现虚假信息？举报该商品</span>
          </div>
        </div>
      </div>

      <div class="card panel">
        <h3>商品留言 <small>{{ comments.length }}</small></h3>
        <div v-if="comments.length" class="comment-list">
          <div v-for="c in comments" :key="c.id" class="comment-item">
            <span class="avatar sm">{{ c.username.slice(0, 1) }}</span>
            <div>
              <div class="c-head"><b>{{ c.username }}</b><span>{{ c.createdAt }}</span></div>
              <div class="c-body">{{ c.content }}</div>
            </div>
          </div>
        </div>
        <div v-else class="muted empty-line">还没有留言，来问问卖家吧</div>
        <div class="comment-input">
          <el-input v-model="commentText" type="textarea" :rows="2" maxlength="300" show-word-limit placeholder="想问点什么？例如：还在吗？可以小刀吗？" />
          <el-button type="primary" @click="submitComment">发表留言</el-button>
        </div>
      </div>

      <div class="card panel">
        <h3>成交评价 <small>{{ reviews.length }}</small></h3>
        <div v-if="reviews.length" class="review-list">
          <div v-for="r in reviews" :key="r.id" class="review-item">
            <div class="r-head">
              <b>{{ r.reviewerName }}</b>
              <el-rate :model-value="r.rating" disabled size="small" />
              <span class="muted">{{ r.createdAt }}</span>
            </div>
            <div class="c-body">{{ r.content || '买家没有填写评价内容' }}</div>
          </div>
        </div>
        <div v-else class="muted empty-line">暂无成交评价，完成交易后买家可以评价</div>
      </div>

      <el-dialog v-model="buyVisible" title="确认下单" width="460px">
        <div class="buy-summary">
          <img v-if="goods.coverUrl" :src="goods.coverUrl" />
          <div>
            <b>{{ goods.title }}</b>
            <div class="price"><span class="yen">¥</span>{{ Number(goods.price).toFixed(2) }}</div>
          </div>
        </div>
        <el-form label-position="top">
          <el-form-item label="自提地点（必填）">
            <el-input v-model="buyForm.pickupLocation" placeholder="如：山南校区图书馆门口 / 3 号宿舍楼下" maxlength="80" />
          </el-form-item>
          <el-form-item label="给卖家留言">
            <el-input v-model="buyForm.remark" type="textarea" :rows="2" maxlength="120" placeholder="方便交易的时间等（选填）" />
          </el-form-item>
        </el-form>
        <div class="muted small-tip">下单后商品会被锁定，请在「我的 - 我买到的」完成模拟支付；取消订单会自动归还库存。</div>
        <template #footer>
          <el-button @click="buyVisible = false">再想想</el-button>
          <el-button type="primary" :loading="submitting" @click="submitBuy">确认下单</el-button>
        </template>
      </el-dialog>

      <el-dialog v-model="reportVisible" title="举报该商品" width="460px">
        <el-form label-position="top">
          <el-form-item label="举报原因">
            <el-select v-model="reportForm.reason" style="width: 100%">
              <el-option v-for="r in reasons" :key="r" :label="r" :value="r" />
            </el-select>
          </el-form-item>
          <el-form-item label="补充说明">
            <el-input v-model="reportForm.detail" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="请描述具体问题，方便管理员核实" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="reportVisible = false">取消</el-button>
          <el-button type="danger" :loading="submitting" @click="submitReport">提交举报</el-button>
        </template>
      </el-dialog>
    </template>
  </div>
</template>

<style scoped>
.detail { display: flex; gap: 28px; padding: 24px; }
.gallery { width: 44%; flex-shrink: 0; }
.main-img { aspect-ratio: 4 / 3; border-radius: 14px; overflow: hidden; background: #eef2f8; }
.main-img img { width: 100%; height: 100%; object-fit: cover; display: block; }
.main-img .fallback { display: flex; width: 100%; height: 100%; align-items: center; justify-content: center; font-size: 64px; }
.thumbs { display: flex; gap: 8px; margin-top: 10px; }
.thumbs img { width: 64px; height: 64px; object-fit: cover; border-radius: 8px; border: 2px solid transparent; cursor: pointer; }
.thumbs img.on { border-color: var(--brand); }
.info { flex: 1; min-width: 0; }
.info h1 { font-size: 23px; margin: 10px 0 8px; line-height: 1.4; }
.price-line { display: flex; align-items: baseline; gap: 10px; margin-bottom: 8px; }
.price.big { font-size: 32px; }
.price.big .yen { font-size: 18px; }
.meta-row { display: flex; gap: 16px; color: #9ca3af; font-size: 12.5px; flex-wrap: wrap; margin-bottom: 12px; }
.desc { color: #4b5563; font-size: 14.5px; line-height: 1.8; margin: 0 0 16px; white-space: pre-wrap; }
.seller-box { display: flex; align-items: center; gap: 10px; padding: 12px 14px; background: #f8fafc; border-radius: 12px; margin-bottom: 16px; }
.seller-meta b { font-size: 14.5px; display: block; }
.seller-meta small { color: var(--muted); font-size: 12px; }
.verified { color: #059669; font-size: 12px; margin-left: 4px; }
.unverified { color: #9ca3af; font-size: 12px; margin-left: 4px; }
.seller-right { margin-left: auto; color: var(--muted); font-size: 13px; }
.actions { display: flex; gap: 10px; flex-wrap: wrap; }
.buy-btn { min-width: 160px; font-weight: 700; }
.report-line { margin-top: 14px; font-size: 12.5px; color: #9ca3af; }
.report-line span { cursor: pointer; }
.report-line span:hover { color: #dc2626; }
.panel { margin-top: 18px; padding: 20px 24px; }
.panel h3 { margin: 0 0 14px; font-size: 17px; }
.panel h3 small { color: var(--muted); font-weight: normal; margin-left: 4px; }
.comment-item { display: flex; gap: 10px; padding: 10px 0; border-bottom: 1px dashed #eef0f5; }
.avatar.sm { width: 32px; height: 32px; font-size: 13px; }
.c-head { display: flex; gap: 10px; align-items: baseline; }
.c-head span { color: #9ca3af; font-size: 12px; }
.c-body { margin-top: 3px; color: #374151; font-size: 14px; white-space: pre-wrap; }
.empty-line { padding: 10px 0 14px; font-size: 13.5px; }
.comment-input { margin-top: 12px; display: flex; flex-direction: column; gap: 10px; align-items: flex-end; }
.review-item { padding: 10px 0; border-bottom: 1px dashed #eef0f5; }
.r-head { display: flex; align-items: center; gap: 10px; margin-bottom: 4px; }
.r-head b { font-size: 14px; }
.buy-summary { display: flex; gap: 12px; align-items: center; margin-bottom: 14px; }
.buy-summary img { width: 64px; height: 64px; object-fit: cover; border-radius: 10px; }
.buy-summary b { display: block; font-size: 14px; margin-bottom: 4px; }
.small-tip { font-size: 12.5px; line-height: 1.7; margin-top: 4px; }
@media (max-width: 760px) {
  .detail { flex-direction: column; padding: 14px; gap: 16px; }
  .gallery { width: 100%; }
  .info h1 { font-size: 19px; }
  .panel { padding: 16px 14px; }
}
</style>
