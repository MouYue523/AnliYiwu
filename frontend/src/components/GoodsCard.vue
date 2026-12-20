<script setup lang="ts">
import type { GoodsVO } from '../api'
import { useRouter } from 'vue-router'

const props = defineProps<{ goods: GoodsVO }>()
const router = useRouter()

function go() {
  router.push(`/goods/${props.goods.id}`)
}
</script>

<template>
  <div class="g-card" @click="go">
    <div class="g-cover">
      <img v-if="goods.coverUrl" :src="goods.coverUrl" :alt="goods.title" loading="lazy" />
      <span v-else class="g-cover-fallback">🛍️</span>
      <span v-if="goods.status !== 'ON_SALE'" class="g-mask">{{ goods.status === 'RESERVED' ? '交易中' : goods.status === 'SOLD' ? '已售出' : '已下架' }}</span>
      <span class="g-cond">{{ goods.conditionLevel }}</span>
    </div>
    <div class="g-body">
      <div class="g-title">{{ goods.title }}</div>
      <div class="g-price">
        <span class="price"><span class="yen">¥</span>{{ Number(goods.price).toFixed(0) }}</span>
        <span v-if="goods.originalPrice" class="origin">¥{{ Number(goods.originalPrice).toFixed(0) }}</span>
      </div>
      <div class="tags">
        <span class="tag blue">{{ goods.campus }}</span>
        <span class="tag">{{ goods.categoryName }}</span>
      </div>
      <div class="g-foot">
        <span class="seller">
          {{ goods.sellerName }}
          <span v-if="goods.sellerVerified" class="verified" title="已通过学号认证">✓ 已认证</span>
        </span>
        <span class="views">👁 {{ goods.viewCount }} · ♥ {{ goods.favoriteCount }}</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.g-card {
  background: #fff; border: 1px solid var(--border); border-radius: 14px; overflow: hidden;
  cursor: pointer; transition: transform 0.18s, box-shadow 0.18s; display: flex; flex-direction: column;
}
.g-card:hover { transform: translateY(-3px); box-shadow: 0 10px 24px rgba(37, 99, 235, 0.12); }
.g-cover { position: relative; aspect-ratio: 4 / 3; background: #eef2f8; overflow: hidden; }
.g-cover img { width: 100%; height: 100%; object-fit: cover; display: block; }
.g-cover-fallback { display: flex; width: 100%; height: 100%; align-items: center; justify-content: center; font-size: 42px; }
.g-cond {
  position: absolute; left: 8px; top: 8px; background: rgba(17, 24, 39, 0.62); color: #fff;
  font-size: 11px; padding: 2px 7px; border-radius: 6px;
}
.g-mask {
  position: absolute; inset: 0; background: rgba(17, 24, 39, 0.52); color: #fff; font-weight: 700;
  display: flex; align-items: center; justify-content: center; font-size: 16px; letter-spacing: 2px;
}
.g-body { padding: 10px 12px 12px; display: flex; flex-direction: column; gap: 6px; flex: 1; }
.g-title {
  font-size: 14px; font-weight: 700; line-height: 1.45; min-height: 40px;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.g-price { display: flex; align-items: baseline; }
.g-foot { display: flex; justify-content: space-between; align-items: center; margin-top: auto; padding-top: 6px; border-top: 1px dashed #eef0f5; font-size: 11.5px; color: #9ca3af; }
.seller { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 62%; }
.verified { color: #059669; font-weight: 600; }
.views { flex-shrink: 0; }
</style>
