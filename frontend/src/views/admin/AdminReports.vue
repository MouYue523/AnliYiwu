<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '../../api'

const list = ref<any[]>([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ page: 1, size: 10, status: 'PENDING' })
const dialogVisible = ref(false)
const submitting = ref(false)
const current = ref<any>(null)
const handleForm = reactive({ action: 'ACCEPT', note: '' })
const statusMap: Record<string, { text: string; cls: string }> = {
  PENDING: { text: '待处理', cls: 'orange' },
  ACCEPTED: { text: '已通过', cls: 'green' },
  REJECTED: { text: '已驳回', cls: 'gray' }
}

async function load() {
  loading.value = true
  try {
    const r = await adminApi.reports({ page: query.page, size: query.size, status: query.status || undefined })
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
function openHandle(row: any) {
  current.value = row
  handleForm.action = 'ACCEPT'
  handleForm.note = ''
  dialogVisible.value = true
}
async function submitHandle() {
  if (!current.value) return
  submitting.value = true
  try {
    await adminApi.handleReport(current.value.id, { action: handleForm.action, note: handleForm.note || undefined })
    dialogVisible.value = false
    ElMessage.success(handleForm.action === 'ACCEPT' ? '已通过举报并下架商品' : '已驳回举报')
    load()
  } finally {
    submitting.value = false
  }
}
onMounted(load)
</script>

<template>
  <div>
    <h2 class="page-title">举报处理</h2>
    <div class="card filter-bar">
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 150px" @change="search">
        <el-option label="待处理" value="PENDING" />
        <el-option label="已通过" value="ACCEPTED" />
        <el-option label="已驳回" value="REJECTED" />
      </el-select>
      <el-button type="primary" @click="search">刷新</el-button>
    </div>
    <div class="card table-card">
      <el-table v-loading="loading" :data="list" style="width: 100%">
        <el-table-column label="被举报商品" min-width="220">
          <template #default="{ row }">
            <div class="g-cell">
              <img v-if="row.goodsCover" :src="row.goodsCover" class="thumb" />
              <div>{{ row.goodsTitle }}<div class="g-sub">商品 #{{ row.goodsId }}</div></div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="举报人" width="110" prop="reporterName" />
        <el-table-column label="原因" width="110">
          <template #default="{ row }"><span class="tag red">{{ row.reason }}</span></template>
        </el-table-column>
        <el-table-column label="补充说明" min-width="200">
          <template #default="{ row }">{{ row.detail || '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="95">
          <template #default="{ row }">
            <span :class="['tag', statusMap[row.status]?.cls]">{{ statusMap[row.status]?.text || row.status }}</span>
          </template>
        </el-table-column>
        <el-table-column label="举报时间" width="150" prop="createdAt" />
        <el-table-column label="处理结果" min-width="170">
          <template #default="{ row }">
            <template v-if="row.status !== 'PENDING'">
              <span class="g-sub">{{ row.handledAt }}</span>
              <div class="g-sub">{{ row.handleNote || '无说明' }}</div>
            </template>
            <span v-else class="muted">待处理</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'PENDING'" type="primary" size="small" round @click="openHandle(row)">处理</el-button>
            <span v-else class="muted">已处理</span>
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

    <el-dialog v-model="dialogVisible" title="处理举报" width="460px">
      <div v-if="current" class="target-box">
        <b>{{ current.goodsTitle }}</b>
        <div class="g-sub">举报原因：{{ current.reason }}；补充说明：{{ current.detail || '无' }}</div>
      </div>
      <el-form label-position="top">
        <el-form-item label="处理结果">
          <el-radio-group v-model="handleForm.action">
            <el-radio value="ACCEPT">通过举报，下架并封禁商品</el-radio>
            <el-radio value="REJECT">驳回举报</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="处理说明">
          <el-input v-model="handleForm.note" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="选填，例如：核实为虚假信息" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button :type="handleForm.action === 'ACCEPT' ? 'danger' : 'primary'" :loading="submitting" @click="submitHandle">确认处理</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.page-title { margin: 0 0 18px; font-size: 21px; }
.filter-bar { padding: 14px 16px; display: flex; gap: 10px; margin-bottom: 14px; }
.table-card { padding: 12px 16px 16px; }
.g-cell { display: flex; align-items: center; gap: 10px; }
.thumb { width: 46px; height: 36px; object-fit: cover; border-radius: 8px; flex-shrink: 0; background: #eef2f8; }
.g-sub { color: var(--muted); font-size: 12px; margin-top: 2px; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
.target-box { background: #f8fafc; border-radius: 10px; padding: 10px 12px; margin-bottom: 14px; font-size: 13.5px; }
</style>
