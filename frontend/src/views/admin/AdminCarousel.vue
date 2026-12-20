<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi, type Carousel } from '../../api'

const list = ref<Carousel[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const editId = ref<number | null>(null)
const form = reactive({ title: '', imageUrl: '', linkUrl: '', sort: 0, status: 1 })

async function load() {
  loading.value = true
  try {
    list.value = await adminApi.carousel()
  } finally {
    loading.value = false
  }
}
function openCreate() {
  editId.value = null
  form.title = ''
  form.imageUrl = ''
  form.linkUrl = ''
  form.sort = list.value.length
  form.status = 1
  dialogVisible.value = true
}
function openEdit(row: Carousel) {
  editId.value = row.id
  form.title = row.title
  form.imageUrl = row.imageUrl
  form.linkUrl = row.linkUrl || ''
  form.sort = row.sort
  form.status = row.status
  dialogVisible.value = true
}
async function save() {
  if (!form.title.trim()) return ElMessage.warning('请填写标题')
  if (!form.imageUrl.trim()) return ElMessage.warning('请填写图片地址')
  saving.value = true
  try {
    const payload = { ...form, title: form.title.trim(), imageUrl: form.imageUrl.trim() }
    if (editId.value) {
      await adminApi.updateCarousel(editId.value, payload)
      ElMessage.success('修改成功')
    } else {
      await adminApi.addCarousel(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}
async function remove(row: Carousel) {
  await ElMessageBox.confirm(`确定删除轮播图「${row.title}」吗？`, '提示', { type: 'warning' })
  await adminApi.deleteCarousel(row.id)
  ElMessage.success('已删除')
  load()
}
onMounted(load)
</script>

<template>
  <div>
    <div class="head-row">
      <h2 class="page-title">轮播图管理</h2>
      <el-button type="primary" round @click="openCreate">+ 新增轮播图</el-button>
    </div>
    <div class="card table-card">
      <el-table v-loading="loading" :data="list" style="width: 100%">
        <el-table-column label="预览" width="170">
          <template #default="{ row }">
            <img :src="row.imageUrl" class="banner-thumb" />
          </template>
        </el-table-column>
        <el-table-column label="标题" min-width="220" prop="title" />
        <el-table-column label="跳转链接" min-width="150">
          <template #default="{ row }">{{ row.linkUrl || '—' }}</template>
        </el-table-column>
        <el-table-column label="排序" width="70" prop="sort" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <span :class="['tag', row.status === 1 ? 'green' : 'gray']">{{ row.status === 1 ? '启用' : '停用' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button size="small" round @click="openEdit(row)">编辑</el-button>
            <el-button size="small" round type="danger" plain @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="editId ? '编辑轮播图' : '新增轮播图'" width="480px">
      <el-form label-position="top">
        <el-form-item label="标题 *">
          <el-input v-model="form.title" maxlength="64" />
        </el-form-item>
        <el-form-item label="图片地址 *">
          <el-input v-model="form.imageUrl" placeholder="如 /seed/banner-1.svg 或上传后的 /uploads/..." />
        </el-form-item>
        <el-form-item label="跳转链接">
          <el-input v-model="form.linkUrl" placeholder="如 /wanted 或 /?categoryId=1（选填）" />
        </el-form-item>
        <div class="row2">
          <el-form-item label="排序（越小越靠前）">
            <el-input-number v-model="form.sort" :min="0" :max="99" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="状态">
            <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.head-row { display: flex; justify-content: space-between; align-items: center; margin-bottom: 18px; }
.page-title { margin: 0; font-size: 21px; }
.table-card { padding: 12px 16px 16px; }
.banner-thumb { width: 150px; height: 46px; object-fit: cover; border-radius: 8px; display: block; background: #eef2f8; }
.row2 { display: grid; grid-template-columns: 1fr 1fr; gap: 0 14px; }
</style>
