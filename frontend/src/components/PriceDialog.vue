<template>
  <el-dialog v-model="visible" :title="product ? `${product.name} · 价格记录` : '价格记录'"
             width="760px" :fullscreen="isMobile" destroy-on-close>
    <div v-if="product">
      <div class="chart-box" ref="chartEl" style="height:280px"></div>

      <el-divider v-if="hasPerm('product:price')" content-position="left">记录当日价格</el-divider>
      <el-form v-if="hasPerm('product:price')" inline :model="form" class="price-form">
        <el-form-item label="日期">
          <el-date-picker v-model="form.date" type="date" value-format="YYYY-MM-DD"
                          placeholder="选择日期" style="width:132px" :clearable="false" />
        </el-form-item>
        <el-form-item label="价格 ¥">
          <el-input-number v-model="form.price" :min="0" :precision="2" :step="10" style="width:124px" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.note" placeholder="如：降价促销、议价后" style="width:150px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="saving" @click="save">保存</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="records.slice().reverse()" size="small" max-height="260" style="width:100%">
        <el-table-column prop="priceDate" label="日期" width="130" />
        <el-table-column prop="price" label="价格" width="120">
          <template #default="{ row }"><b class="price-sell">¥{{ money(row.price) }}</b></template>
        </el-table-column>
        <el-table-column prop="note" label="备注" show-overflow-tooltip />
        <el-table-column v-if="hasPerm('product:price')" label="操作" width="80">
          <template #default="{ row }">
            <el-button link type="danger" size="small" @click="removeRecord(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </el-dialog>
</template>

<script setup>
import { ref, watch, computed, onBeforeUnmount, nextTick } from 'vue'
import * as echarts from 'echarts'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'
import { hasPerm } from '../utils/auth'

const props = defineProps({ modelValue: Boolean, product: Object })
const emit = defineEmits(['update:modelValue', 'saved'])

const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v)
})
const isMobile = computed(() => window.innerWidth < 640)
const chartEl = ref()
const records = ref([])
const saving = ref(false)
const form = ref({ date: today(), price: null, note: '' })
let chart = null

const money = (v) => Number(v).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
function today() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

const load = async () => {
  if (!props.product) return
  records.value = await api.priceHistory(props.product.id)
  render()
}

const render = async () => {
  await nextTick()
  if (!chartEl.value) return
  if (!chart) chart = echarts.init(chartEl.value)
  chart.setOption({
    grid: { left: 50, right: 20, top: 30, bottom: 40 },
    tooltip: { trigger: 'axis', formatter: (p) => `${p[0].axisValue}<br/>价格：¥${money(p[0].value[1])}` },
    xAxis: { type: 'category', data: records.value.map(r => r.priceDate), axisLabel: { fontSize: 11 } },
    yAxis: { type: 'value', scale: true, axisLabel: { formatter: '¥{value}' } },
    series: [{
      name: '价格', type: 'line', smooth: true, symbolSize: 7,
      data: records.value.map(r => [r.priceDate, Number(r.price)]),
      lineStyle: { width: 3, color: '#3a6ff2' },
      itemStyle: { color: '#3a6ff2' },
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(58,111,242,.35)' },
          { offset: 1, color: 'rgba(58,111,242,.02)' }
        ])
      }
    }]
  }, true)
}

const save = async () => {
  if (form.value.price == null) return ElMessage.warning('请输入价格')
  saving.value = true
  try {
    await api.recordPrice(props.product.id, {
      price: form.value.price, priceDate: form.value.date, note: form.value.note
    })
    ElMessage.success('已记录')
    form.value.note = ''
    await load()
    emit('saved')
  } finally { saving.value = false }
}

const removeRecord = (row) => {
  ElMessageBox.confirm('删除这条价格记录？', '提示', { type: 'warning' })
    .then(async () => {
      await api.deletePrice(props.product.id, row.id)
      await load()
      emit('saved')
    }).catch(() => {})
}

watch(() => props.modelValue, (v) => {
  if (v) load()
  else if (chart) { chart.dispose(); chart = null }
})
onBeforeUnmount(() => chart && chart.dispose())
window.addEventListener('resize', () => chart && chart.resize())
</script>

<style scoped>
.price-form { display: flex; flex-wrap: wrap; gap: 4px; }
</style>
