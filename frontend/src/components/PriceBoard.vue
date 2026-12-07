<template>
  <div>
    <div class="panel toolbar">
      <el-select v-model="chosen" multiple filterable collapse-tags collapse-tags-tooltip
                 placeholder="选择要对比的物品" style="min-width:320px; flex:1">
        <el-option v-for="p in products" :key="p.id" :label="p.name" :value="p.id" />
      </el-select>
      <el-button type="primary" plain @click="loadCharts">刷新</el-button>
    </div>

    <div class="panel" style="margin-bottom:16px">
      <div class="chart-box" ref="chartEl" style="height:380px"></div>
    </div>

    <div class="panel">
      <el-table :data="rows" size="small" style="width:100%">
        <el-table-column prop="name" label="物品" min-width="180" show-overflow-tooltip />
        <el-table-column prop="category" label="品类" width="100" />
        <el-table-column label="当前价格" width="130">
          <template #default="{ row }">
            <b v-if="row.latestPrice" class="price-sell">¥{{ money(row.latestPrice) }}</b>
            <span v-else class="muted">未记录</span>
          </template>
        </el-table-column>
        <el-table-column label="较首日" width="120">
          <template #default="{ row }">
            <span v-if="row.change !== null" :class="row.change >= 0 ? 'price-buy' : 'price-sell'">
              {{ row.change >= 0 ? '+' : '' }}{{ row.change }}%
            </span>
            <span v-else class="muted">-</span>
          </template>
        </el-table-column>
        <el-table-column label="记录天数" width="110">
          <template #default="{ row }">{{ row.days }} 天</template>
        </el-table-column>
        <el-table-column prop="latestPriceDate" label="最近记录" width="130" />
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import * as echarts from 'echarts'
import api from '../api'

const products = ref([])
const chosen = ref([])
const chartEl = ref()
const history = ref({})
let chart = null

const money = (v) => Number(v).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })

const rows = computed(() => {
  const ids = chosen.value.length ? chosen.value : products.value.slice(0, 5).map(p => p.id)
  return ids.map(id => {
    const p = products.value.find(x => x.id === id) || {}
    const list = history.value[id] || []
    const first = list.length ? Number(list[0].price) : null
    const last = list.length ? Number(list[list.length - 1].price) : null
    return {
      ...p,
      latestPrice: last ?? p.latestPrice,
      latestPriceDate: list.length ? list[list.length - 1].priceDate : p.latestPriceDate,
      days: list.length,
      change: first && last ? +(((last - first) / first) * 100).toFixed(2) : null
    }
  })
})

const COLORS = ['#3a6ff2', '#18a058', '#e0533f', '#b06ce0', '#e6a23c', '#13c2c2', '#722ed1', '#eb2f96']

const render = async () => {
  await nextTick()
  if (!chartEl.value) return
  if (!chart) chart = echarts.init(chartEl.value)
  const ids = chosen.value.length ? chosen.value : products.value.slice(0, 5).map(p => p.id)
  const dates = ids.length ? (history.value[ids[0]] || []).map(r => r.priceDate) : []
  chart.setOption({
    color: COLORS,
    grid: { left: 60, right: 24, top: 40, bottom: 50 },
    tooltip: { trigger: 'axis', valueFormatter: (v) => (v == null ? '-' : '¥' + money(v)) },
    legend: { top: 6, type: 'scroll' },
    xAxis: { type: 'category', data: dates, axisLabel: { fontSize: 11 } },
    yAxis: { type: 'value', scale: true, axisLabel: { formatter: '¥{value}' } },
    series: ids.map((id, i) => {
      const p = products.value.find(x => x.id === id)
      const list = history.value[id] || []
      return {
        name: p ? p.name : id, type: 'line', smooth: true, symbolSize: 6,
        data: list.map(r => [r.priceDate, Number(r.price)]),
        lineStyle: { width: 2.5 }, emphasis: { focus: 'series' }
      }
    })
  }, true)
}

const loadCharts = async () => {
  products.value = await api.listProducts({ sort: 'updatedAt,desc' })
  const ids = chosen.value.length ? chosen.value : products.value.slice(0, 5).map(p => p.id)
  const result = await Promise.all(ids.map(id => api.priceHistory(id)))
  const map = {}
  ids.forEach((id, i) => { map[id] = result[i] })
  history.value = map
  render()
}

onMounted(loadCharts)
onBeforeUnmount(() => chart && chart.dispose())
window.addEventListener('resize', () => chart && chart.resize())
</script>
