<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi, type UserVO } from '../../api'

const list = ref<UserVO[]>([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ page: 1, size: 10, keyword: '' })

async function load() {
  loading.value = true
  try {
    const r = await adminApi.users({ page: query.page, size: query.size, keyword: query.keyword || undefined })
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
async function toggleStatus(u: UserVO) {
  const next = u.status === 1 ? 0 : 1
  await ElMessageBox.confirm(`确定${next === 0 ? '禁用' : '启用'}用户「${u.username}」吗？`, '提示', { type: 'warning' })
  await adminApi.updateUserStatus(u.id, next)
  ElMessage.success(next === 0 ? '已禁用' : '已启用')
  load()
}
onMounted(load)
</script>

<template>
  <div>
    <h2 class="page-title">用户管理</h2>
    <div class="card filter-bar">
      <el-input v-model="query.keyword" placeholder="搜索昵称 / 手机号 / 学号 / 学院" clearable style="width: 280px" @keyup.enter="search" />
      <el-button type="primary" @click="search">查询</el-button>
    </div>
    <div class="card table-card">
      <el-table v-loading="loading" :data="list" style="width: 100%">
        <el-table-column label="用户" min-width="150">
          <template #default="{ row }">
            <div class="u-cell">
              <span class="avatar">{{ row.username.slice(0, 1) }}</span>
              <div>
                <div class="u-name">{{ row.username }}
                  <span v-if="row.role === 'ADMIN'" class="tag purple">管理员</span>
                </div>
                <div class="u-sub">{{ row.phone }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="校区 / 学院" min-width="190">
          <template #default="{ row }">
            <div>{{ row.campus || '—' }}</div>
            <div class="u-sub">{{ row.college || '未填写学院' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="学号 / 实名" min-width="140">
          <template #default="{ row }">
            <div>{{ row.studentNo || '—' }}</div>
            <div class="u-sub">{{ row.realName || '未填写' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="认证" width="90">
          <template #default="{ row }">
            <span :class="['tag', row.verified ? 'green' : 'gray']">{{ row.verified ? '已认证' : '未认证' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="信用分" width="80" prop="creditScore" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <span :class="['tag', row.status === 1 ? 'green' : 'red']">{{ row.status === 1 ? '正常' : '已禁用' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="注册时间" width="150" prop="createdAt" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.role !== 'ADMIN'"
              size="small" round :type="row.status === 1 ? 'danger' : 'success'" plain
              @click="toggleStatus(row)"
            >{{ row.status === 1 ? '禁用' : '启用' }}</el-button>
            <span v-else class="muted">—</span>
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
.filter-bar { padding: 14px 16px; display: flex; gap: 10px; margin-bottom: 14px; }
.table-card { padding: 12px 16px 16px; }
.u-cell { display: flex; align-items: center; gap: 9px; }
.u-name { font-weight: 700; font-size: 13.5px; display: flex; align-items: center; gap: 5px; }
.u-sub { color: var(--muted); font-size: 12px; margin-top: 2px; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>
