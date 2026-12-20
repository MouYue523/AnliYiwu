<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts/core'
import type { EChartsType } from 'echarts/core'
import { PieChart, BarChart } from 'echarts/charts'
import { TooltipComponent, LegendComponent, GridComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { adminApi, type StatsVO } from '../../api'

echarts.use([PieChart, BarChart, TooltipComponent, LegendComponent, GridComponent, CanvasRenderer])

const stats = ref<StatsVO | null>(null)
const loading = ref(true)
const pieRef = ref<HTMLDivElement>()
const barRef = ref<HTMLDivElement>()
let pieChart: EChartsType | null = null
let barChart: EChartsType | null = null

const statusNames: Record<string, string> = {
  PENDING_PAYMENT: '待付款', PAID: '待发货', SHIPPED: '待收货', COMPLETED: '已完成', CANCELLED: '已取消'
}

function renderCharts() {
  if (!stats.value) return
  const statusData = Object.entries(stats.value.orderStatus)
    .filter(([, v]) => v > 0)
    .map(([k, v]) => ({ name: statusNames[k] || k, value: v }))

  if (pieRef.value) {
    pieChart = echarts.init(pieRef.value)
    pieChart.setOption({
      tooltip: { trigger: 'item' },
      legend: { bottom: 0 },
      color: ['#f59e0b', '#3b82f6', '#8b5cf6', '#10b981', '#9ca3af'],
      series: [{
        name: '订单状态',
        type: 'pie',
        radius: ['42%', '68%'],
        center: ['50%', '44%'],
        itemStyle: { borderRadius: 8, borderColor: '#fff', borderWidth: 2 },
        label: { formatter: '{b}\n{c} 单' },
        data: statusData.length ? statusData : [{ name: '暂无订单', value: 1 }]
      }]
    })
  }
  if (barRef.value) {
    barChart = echarts.init(barRef.value)
    const cats = stats.value.categoryGoods
    barChart.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: 40, right: 20, top: 30, bottom: 40 },
      xAxis: { type: 'category', data: cats.map(c => c.name), axisLabel: { interval: 0, rotate: 20, fontSize: 11 } },
      yAxis: { type: 'value', minInterval: 1 },
      series: [{
        type: 'bar',
        barWidth: '46%',
        itemStyle: {
          borderRadius: [8, 8, 0, 0],
          color: {
            type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
            colorStops: [
              { offset: 0, color: '#2563eb' },
              { offset: 1, color: '#93c5fd' }
            ]
          }
        },
        data: cats.map(c => c.value)
      }]
    })
  }
}
function onResize() {
  pieChart?.resize()
  barChart?.resize()
}
onMounted(async () => {
  try {
    stats.value = await adminApi.stats()
    await nextTick()
    renderCharts()
    window.addEventListener('resize', onResize)
  } finally {
    loading.value = false
  }
})
onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  pieChart?.dispose()
  barChart?.dispose()
})
</script>

<template>
  <div v-loading="loading">
    <h2 class="page-title">数据概览</h2>
    <div v-if="stats" class="stat-grid">
      <div class="stat-card card">
        <span class="stat-ico blue">👥</span>
        <div><b>{{ stats.userCount }}</b><span>注册用户</span></div>
      </div>
      <div class="stat-card card">
        <span class="stat-ico teal">🛍️</span>
        <div><b>{{ stats.goodsCount }}</b><span>闲置商品</span></div>
      </div>
      <div class="stat-card card">
        <span class="stat-ico purple">🧾</span>
        <div><b>{{ stats.orderCount }}</b><span>交易订单</span></div>
      </div>
      <div class="stat-card card">
        <span class="stat-ico orange">📣</span>
        <div><b>{{ stats.wantedCount }}</b><span>求购信息</span></div>
      </div>
      <div class="stat-card card" :class="{ alert: stats.pendingReportCount > 0 }">
        <span class="stat-ico red">⚠️</span>
        <div><b>{{ stats.pendingReportCount }}</b><span>待处理举报</span></div>
      </div>
    </div>
    <div class="chart-grid">
      <div class="card chart-card">
        <h3>订单状态分布</h3>
        <div ref="pieRef" class="chart"></div>
      </div>
      <div class="card chart-card">
        <h3>各分类商品数量</h3>
        <div ref="barRef" class="chart"></div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.page-title { margin: 0 0 18px; font-size: 21px; }
.stat-grid { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 14px; }
.stat-card { padding: 18px; display: flex; align-items: center; gap: 12px; }
.stat-card.alert { border-color: #fca5a5; box-shadow: 0 0 0 3px #fef2f2; }
.stat-ico { width: 44px; height: 44px; border-radius: 12px; display: flex; align-items: center; justify-content: center; font-size: 21px; flex-shrink: 0; }
.stat-ico.blue { background: #eef3fe; } .stat-ico.teal { background: #ecfdf5; }
.stat-ico.purple { background: #f5f3ff; } .stat-ico.orange { background: #fff7ed; } .stat-ico.red { background: #fef2f2; }
.stat-card b { display: block; font-size: 26px; line-height: 1.1; }
.stat-card span:not(.stat-ico) { color: var(--muted); font-size: 12.5px; }
.chart-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-top: 18px; }
.chart-card { padding: 18px 20px; }
.chart-card h3 { margin: 0 0 6px; font-size: 16px; }
.chart { height: 320px; width: 100%; }
@media (max-width: 1080px) { .stat-grid { grid-template-columns: repeat(3, 1fr); } }
@media (max-width: 780px) { .chart-grid { grid-template-columns: 1fr; } .stat-grid { grid-template-columns: repeat(2, 1fr); } }
</style>
