<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { goodsApi, metaApi, type Category, type Carousel, type GoodsVO } from '../api'
import GoodsCard from '../components/GoodsCard.vue'

const route = useRoute()
const router = useRouter()
const categories = ref<Category[]>([])
const banners = ref<Carousel[]>([])
const hot = ref<GoodsVO[]>([])
const goods = ref<GoodsVO[]>([])
const total = ref(0)
const loading = ref(false)
const campuses = ['', '山南校区', '洞山校区']
const query = reactive({
  page: 1,
  size: 12,
  keyword: '',
  campus: '',
  categoryId: undefined as number | undefined,
  sort: 'latest'
})

async function loadMeta() {
  const [c, b] = await Promise.all([metaApi.categories(), metaApi.carousel()])
  categories.value = c
  banners.value = b
  const qCat = Number(route.query.categoryId)
  if (qCat) query.categoryId = qCat
}
async function loadHot() {
  hot.value = await goodsApi.hot(4)
}
async function loadGoods() {
  loading.value = true
  try {
    const r = await goodsApi.page({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      categoryId: query.categoryId,
      campus: query.campus || undefined,
      sort: query.sort
    })
    goods.value = r.list
    total.value = r.total
  } finally {
    loading.value = false
  }
}
function search() {
  query.page = 1
  loadGoods()
}
function pickCampus(c: string) {
  query.campus = c
  query.page = 1
  loadGoods()
}
function pickCategory(id?: number) {
  query.categoryId = id
  query.page = 1
  loadGoods()
}
function onSortChange() {
  query.page = 1
  loadGoods()
}
function onPageChange(p: number) {
  query.page = p
  loadGoods()
}
function openBanner(b: Carousel) {
  if (!b.linkUrl) return
  if (b.linkUrl.includes('categoryId=1')) pickCategory(1)
  else if (b.linkUrl.startsWith('/wanted')) router.push('/wanted')
}
onMounted(async () => {
  await loadMeta()
  loadHot()
  loadGoods()
})
</script>

<template>
  <div>
    <section class="page-banner hero">
      <div class="hero-text">
        <h2>在安理，让闲置找到新主人</h2>
        <p class="hero-sub">教材 · 数码 · 单车 · 宿舍好物 —— 山南 / 洞山校区面对面交易，学号认证更放心</p>
        <div class="hero-search">
          <el-input v-model="query.keyword" size="large" placeholder="搜索想要的闲置，如：高数、自行车、iPad" clearable @keyup.enter="search" />
          <el-button type="warning" size="large" @click="search">搜索</el-button>
        </div>
        <div class="hero-campus">
          <span>校区：</span>
          <button v-for="c in campuses" :key="c" :class="['pill', { on: query.campus === c }]" @click="pickCampus(c)">
            {{ c || '全部校区' }}
          </button>
        </div>
      </div>
      <div class="hero-side">
        <div><b>{{ total }}</b><span>在售闲置</span></div>
        <div><b>{{ categories.length }}</b><span>闲置分类</span></div>
        <div><b>2</b><span>覆盖校区</span></div>
      </div>
    </section>

    <el-carousel v-if="banners.length" class="banner-carousel" height="210px" :interval="5000" indicator-position="none">
      <el-carousel-item v-for="b in banners" :key="b.id" @click="openBanner(b)">
        <img :src="b.imageUrl" :alt="b.title" class="banner-img" />
      </el-carousel-item>
    </el-carousel>

    <div class="cat-row">
      <button :class="['cat-chip', { on: !query.categoryId }]" @click="pickCategory(undefined)">
        <span class="cat-ico">🧺</span><span>全部</span>
      </button>
      <button v-for="c in categories" :key="c.id" :class="['cat-chip', { on: query.categoryId === c.id }]" @click="pickCategory(c.id)">
        <span class="cat-ico">{{ c.icon }}</span><span>{{ c.name }}</span>
      </button>
    </div>

    <div class="section-head">
      <h3>热门好物<span class="sub">大家都在看</span></h3>
    </div>
    <div v-if="hot.length" class="grid hot-grid">
      <GoodsCard v-for="g in hot" :key="g.id" :goods="g" />
    </div>
    <div v-else class="card empty"><div class="big">🛍️</div>还没有在售的闲置，快去发布第一件吧</div>

    <div class="section-head">
      <h3>最新闲置<span class="sub">共 {{ total }} 件</span></h3>
      <el-select v-model="query.sort" style="width: 150px" @change="onSortChange">
        <el-option label="最新发布" value="latest" />
        <el-option label="最多浏览" value="hot" />
        <el-option label="价格从低到高" value="priceAsc" />
        <el-option label="价格从高到低" value="priceDesc" />
      </el-select>
    </div>
    <div v-loading="loading" class="grid">
      <GoodsCard v-for="g in goods" :key="g.id" :goods="g" />
    </div>
    <div v-if="!loading && !goods.length" class="card empty">
      <div class="big">🔍</div>没有找到符合条件的闲置，换个关键词或分类试试
    </div>
    <div v-if="total > query.size" class="pager">
      <el-pagination
        background
        layout="prev, pager, next"
        :total="total"
        :page-size="query.size"
        :current-page="query.page"
        @current-change="onPageChange"
      />
    </div>
  </div>
</template>

<style scoped>
.hero { display: flex; justify-content: space-between; gap: 24px; align-items: center; }
.hero-text { flex: 1; }
.hero-sub { margin-bottom: 16px !important; }
.hero-search { display: flex; gap: 10px; max-width: 560px; margin-bottom: 14px; }
.hero-search :deep(.el-input__wrapper) { border-radius: 12px; }
.hero-search .el-button { border-radius: 12px; font-weight: 700; }
.hero-campus { display: flex; align-items: center; gap: 8px; font-size: 13px; flex-wrap: wrap; }
.pill {
  border: 1px solid rgba(255, 255, 255, 0.45); background: rgba(255, 255, 255, 0.14); color: #fff;
  border-radius: 20px; padding: 4px 12px; cursor: pointer; font-size: 13px; transition: all 0.15s;
}
.pill.on { background: #fff; color: #1d4ed8; font-weight: 700; border-color: #fff; }
.hero-side { display: flex; gap: 26px; position: relative; z-index: 1; }
.hero-side div { text-align: center; }
.hero-side b { display: block; font-size: 30px; line-height: 1.1; }
.hero-side span { font-size: 12.5px; opacity: 0.85; }
.banner-carousel { margin-top: 18px; border-radius: 16px; overflow: hidden; }
.banner-img { width: 100%; height: 100%; object-fit: cover; display: block; cursor: pointer; }
.cat-row { display: flex; gap: 10px; overflow-x: auto; padding: 18px 2px 4px; }
.cat-chip {
  display: inline-flex; align-items: center; gap: 6px; white-space: nowrap;
  padding: 9px 16px; border-radius: 12px; border: 1px solid var(--border); background: #fff;
  font-size: 14px; color: #4b5563; cursor: pointer; transition: all 0.15s;
}
.cat-chip:hover { border-color: var(--brand); color: var(--brand); }
.cat-chip.on { background: #eef3fe; border-color: var(--brand); color: var(--brand); font-weight: 700; }
.cat-ico { font-size: 17px; }
.grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 16px; }
.pager { display: flex; justify-content: center; margin-top: 22px; }
@media (max-width: 980px) { .grid { grid-template-columns: repeat(3, minmax(0, 1fr)); } .hero-side { display: none; } }
@media (max-width: 680px) {
  .grid { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }
  .hot-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .banner-carousel :deep(.el-carousel__container) { height: 150px !important; }
}
</style>
