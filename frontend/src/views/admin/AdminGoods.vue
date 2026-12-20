<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi, type GoodsVO } from '../../api'

const list = ref<GoodsVO[]>([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ page: 1, size: 10, status: '', keyword: '' })
const statusMap: Record<string, { text: string; cls: string }> = {
  ON_SALE: { text: '在售', cls: 'green' },
  RESERVED: { text: '交易中', cls: 'orange' },
  SOLD: { text: '已售出', cls: 'blue' },
  OFF_SHELF: { text: '已下架', cls: 'gray' },
  BLOCKED: { text: '已封禁', cls: 'red' }
}

async function load() {
  loading.value = true
  try {
    const r = await adminApi.goods({
      page: query.page, size: query.size,
      status: query.status || undefined, keyword: query.keyword || undefined
    })
    list.value = r.list
    total.value = r.total
  } finally {
    loading.value = false
  }
}
function search() {
  query.page = 1
  load()
}
async function changeStatus(g: GoodsVO, status: string, label: string) {
  await ElMessageBox.confirm(`确定将「${g.title}」${label}吗？`, '提示', { type: 'warning' })
  await adminApi.updateGoodsStatus(g.id, status)
  ElMessage.success(`操作成功：${label}`)
  load()
}
onMounted(load)
</script>

<template>
  <div>
    <h2 class="page-title">商品管理</h2>
    <div class="card filter-bar">
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 150px" @change="search">
        <el-option label="在售" value="ON_SALE" />
        <el-option label="交易中" value="RESERVED" />
        <el-option label="已售出" value="SOLD" />
        <el-option label="已下架" value="OFF_SHELF" />
        <el-option label="已封禁" value="BLOCKED" />
      </el-select>
      <el-input v-model="query.keyword" placeholder="搜索商品标题" clearable style="width: 240px" @keyup.enter="search" />
      <el-button type="primary" @click="search">查询</el-button>
    </div>
    <div class="card table-card">
      <el-table v-loading="loading" :data="list" style="width: 100%">
        <el-table-column label="商品" min-width="260">
          <template #default="{ row }">
            <div class="g-cell">
              <img v-if="row.coverUrl" :src="row.coverUrl" class="thumb" />
              <div>
                <div class="g-name">{{ row.title }}</div>
                <div class="g-sub">#{{ row.id }} · {{ row.categoryName }} · {{ row.conditionLevel }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="价格" width="100">
          <template #default="{ row }"><span class="price">¥{{ Number(row.price).toFixed(2) }}</span></template>
        </el-table-column>
        <el-table-column label="卖家 / 校区" min-width="140">
          <template #default="{ row }">
            <div>{{ row.sellerName }} <span v-if="row.sellerVerified" class="verified">✓</span></div>
            <div class="g-sub">{{ row.campus }}</div>
          </template>
        </el-table-column>
        <el-table-column label="浏览 / 收藏" width="110">
          <template #default="{ row }">{{ row.viewCount }} / {{ row.favoriteCount }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <span :class="['tag', statusMap[row.status]?.cls]">{{ statusMap[row.status]?.text || row.status }}</span>
          </template>
        </el-table-column>
        <el-table-column label="发布时间" width="150" prop="createdAt" />
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'ON_SALE'" size="small" round @click="changeStatus(row, 'OFF_SHELF', '下架')">下架</el-button>
            <el-button v-if="row.status === 'OFF_SHELF' || row.status === 'BLOCKED'" size="small" round type="success" plain @click="changeStatus(row, 'ON_SALE', '恢复上架')">上架</el-button>
            <el-button v-if="row.status !== 'BLOCKED'" size="small" round type="danger" plain @click="changeStatus(row, 'BLOCKED', '封禁')">封禁</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination
          background layout="total, prev, pager, next"
          :total="total" :page-size="query.size" :current-page="query.page"
          @current-change="(p: number) => { query.page = p; load() }"
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.page-title { margin: 0 0 18px; font-size: 21px; }
.filter-bar { padding: 14px 16px; display: flex; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
.table-card { padding: 12px 16px 16px; }
.g-cell { display: flex; align-items: center; gap: 10px; }
.thumb { width: 52px; height: 40px; object-fit: cover; border-radius: 8px; flex-shrink: 0; background: #eef2f8; }
.g-name { font-weight: 700; font-size: 13.5px; line-height: 1.4; }
.g-sub { color: var(--muted); font-size: 12px; margin-top: 2px; }
.verified { color: #059669; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>
