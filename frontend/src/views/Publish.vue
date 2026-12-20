<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { goodsApi, metaApi, uploadApi, type Category } from '../api'

const route = useRoute()
const router = useRouter()
const editId = route.query.id ? Number(route.query.id) : null
const categories = ref<Category[]>([])
const campuses = ['山南校区', '洞山校区']
const conditions = ['全新', '九五新', '九成新', '八成新', '七成新', '六成新']
const submitting = ref(false)
const uploading = ref(false)
const form = reactive({
  title: '',
  description: '',
  price: undefined as number | undefined,
  originalPrice: undefined as number | undefined,
  categoryId: undefined as number | undefined,
  campus: '山南校区',
  conditionLevel: '九成新',
  stock: 1,
  coverUrl: ''
})
const isEdit = computed(() => !!editId)

async function load() {
  categories.value = await metaApi.categories()
  if (editId) {
    try {
      const g = await goodsApi.detail(editId)
      form.title = g.title
      form.description = g.description || ''
      form.price = Number(g.price)
      form.originalPrice = g.originalPrice ? Number(g.originalPrice) : undefined
      form.categoryId = g.categoryId
      form.campus = g.campus
      form.conditionLevel = g.conditionLevel
      form.stock = g.stock
      form.coverUrl = g.coverUrl || ''
    } catch {
      router.replace('/me?tab=goods')
    }
  }
}
async function customUpload(opts: any) {
  uploading.value = true
  try {
    const r = await uploadApi.upload(opts.file)
    form.coverUrl = r.url
    opts.onSuccess(r)
    ElMessage.success('图片上传成功')
  } catch (e) {
    opts.onError(e)
  } finally {
    uploading.value = false
  }
}
async function submit() {
  if (!form.title.trim()) return ElMessage.warning('请填写标题')
  if (!form.categoryId) return ElMessage.warning('请选择分类')
  if (!form.price || form.price <= 0) return ElMessage.warning('请填写正确的价格')
  if (!form.campus) return ElMessage.warning('请选择校区')
  const payload = {
    title: form.title.trim(),
    description: form.description.trim() || undefined,
    price: form.price,
    originalPrice: form.originalPrice || undefined,
    categoryId: form.categoryId,
    campus: form.campus,
    conditionLevel: form.conditionLevel,
    stock: form.stock || 1,
    coverUrl: form.coverUrl || undefined,
    images: form.coverUrl ? [form.coverUrl] : []
  }
  submitting.value = true
  try {
    if (editId) {
      await goodsApi.update(editId, payload)
      ElMessage.success('修改成功')
      router.push({ path: '/me', query: { tab: 'goods' } })
    } else {
      const id = await goodsApi.create(payload)
      ElMessage.success('发布成功')
      router.push(`/goods/${id}`)
    }
  } finally {
    submitting.value = false
  }
}
onMounted(load)
</script>

<template>
  <div class="publish-wrap">
    <div class="page-banner nb">
      <h2>{{ isEdit ? '编辑闲置' : '发布闲置' }}</h2>
      <p>闲置不浪费，学长学姐的教材、单车、数码好物都能在安理找到新主人</p>
    </div>
    <div class="card form-card">
      <el-form label-position="top">
        <el-form-item label="标题 *">
          <el-input v-model="form.title" maxlength="50" show-word-limit placeholder="一句话说清楚：品牌 / 型号 / 成色，如《高等数学》同济第七版 上下册" />
        </el-form-item>
        <div class="row2">
          <el-form-item label="分类 *">
            <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 100%">
              <el-option v-for="c in categories" :key="c.id" :label="`${c.icon} ${c.name}`" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="所在校区 *">
            <el-select v-model="form.campus" style="width: 100%">
              <el-option v-for="c in campuses" :key="c" :label="c" :value="c" />
            </el-select>
          </el-form-item>
          <el-form-item label="售价（元）*">
            <el-input-number v-model="form.price" :min="0.01" :max="999999" :precision="2" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="原价（元，选填）">
            <el-input-number v-model="form.originalPrice" :min="0" :max="999999" :precision="2" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="成色">
            <el-select v-model="form.conditionLevel" style="width: 100%">
              <el-option v-for="c in conditions" :key="c" :label="c" :value="c" />
            </el-select>
          </el-form-item>
          <el-form-item label="数量">
            <el-input-number v-model="form.stock" :min="1" :max="99" controls-position="right" style="width: 100%" />
          </el-form-item>
        </div>
        <el-form-item label="商品描述">
          <el-input v-model="form.description" type="textarea" :rows="5" maxlength="1000" show-word-limit placeholder="描述成色细节、购买时间、转手原因、交易地点等，写得越清楚越好卖～" />
        </el-form-item>
        <el-form-item label="商品封面图">
          <div class="upload-box">
            <el-upload
              :show-file-list="false"
              :http-request="customUpload"
              accept="image/jpeg,image/png,image/gif,image/webp"
              :disabled="uploading"
            >
              <div class="upload-trigger" v-loading="uploading">
                <img v-if="form.coverUrl" :src="form.coverUrl" class="preview" />
                <span v-else class="upload-placeholder">📷 点击上传封面图</span>
              </div>
            </el-upload>
            <div class="upload-tip">
              <p>支持 jpg / png / gif / webp，单张不超过 5MB</p>
              <p>没有合适图片也可以先不传，系统会用默认占位图</p>
            </div>
          </div>
        </el-form-item>
        <div class="btns">
          <el-button type="primary" size="large" :loading="submitting" @click="submit">
            {{ isEdit ? '保存修改' : '立即发布' }}
          </el-button>
          <el-button size="large" @click="router.back()">取消</el-button>
        </div>
      </el-form>
    </div>
  </div>
</template>

<style scoped>
.publish-wrap { max-width: 820px; margin: 0 auto; }
.nb { margin-bottom: 18px; }
.form-card { padding: 24px 28px; }
.row2 { display: grid; grid-template-columns: repeat(2, 1fr); gap: 0 18px; }
.upload-box { display: flex; gap: 16px; align-items: flex-start; }
.upload-trigger {
  width: 180px; height: 135px; border-radius: 12px; border: 2px dashed #cfd8e6;
  display: flex; align-items: center; justify-content: center; cursor: pointer; overflow: hidden;
  background: #f8fafc; transition: all 0.15s;
}
.upload-trigger:hover { border-color: var(--brand); background: #f1f5ff; }
.preview { width: 100%; height: 100%; object-fit: cover; }
.upload-placeholder { color: var(--muted); font-size: 13px; text-align: center; padding: 10px; }
.upload-tip p { margin: 0 0 6px; font-size: 12.5px; color: var(--muted); line-height: 1.6; }
.btns { display: flex; gap: 12px; margin-top: 8px; }
@media (max-width: 640px) { .row2 { grid-template-columns: 1fr; } .form-card { padding: 18px 16px; } }
</style>
