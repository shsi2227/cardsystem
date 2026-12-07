<template>
  <view class="page">
    <view class="card" v-if="product">
      <view class="head">
        <image class="cover" :src="fullUrl(product.coverUrl)" mode="aspectFill" />
        <view class="base">
          <view class="name">{{ product.name }}</view>
          <view class="tags">
            <text v-if="product.category" class="tag">{{ product.category }}</text>
            <text v-if="product.hasDefect" class="tag defect">有瑕疵</text>
          </view>
          <view class="prices">
            <text class="price-sell">¥{{ money(product.sellPrice) }}</text>
            <text class="muted">进货 ¥{{ money(product.buyPrice) }} · 库存 {{ product.quantity }}</text>
          </view>
          <view v-if="product.hasDefect" class="defect">瑕疵：{{ product.defectDesc || '有' }}</view>
          <view v-if="product.remark" class="remark">{{ product.remark }}</view>
        </view>
      </view>
    </view>

    <!-- 价格曲线 -->
    <view class="card" style="margin-top:20rpx">
      <view class="title">价格走势 <text class="muted">（{{ records.length }} 条记录）</text></view>
      <canvas type="2d" id="chart" class="chart"></canvas>
    </view>

    <!-- 记录价格 -->
    <view class="card" style="margin-top:20rpx">
      <view class="title">记录当日价格</view>
      <view class="form-row">
        <picker mode="date" :value="form.date" @change="e => form.date = e.detail.value">
          <view class="input">{{ form.date }}</view>
        </picker>
        <input class="input" type="digit" v-model="form.price" placeholder="价格 ¥" />
      </view>
      <input class="input" v-model="form.note" placeholder="备注（可选）" />
      <button class="btn" @click="save">保存记录</button>
    </view>

    <!-- 历史记录 -->
    <view class="card" style="margin-top:20rpx">
      <view class="title">历史记录</view>
      <view v-for="r in records.slice().reverse()" :key="r.id" class="row">
        <text>{{ r.priceDate }}</text>
        <text class="price-sell">¥{{ money(r.price) }}</text>
        <text class="muted">{{ r.note || '' }}</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { api, BASE_URL } from '../../utils/request.js'

const product = ref(null)
const records = ref([])
const form = reactive({ date: today(), price: '', note: '' })

function today() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}
const money = (v) => v == null ? '-' : Number(v).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
const fullUrl = (u) => !u ? '' : (u.startsWith('http') ? u : BASE_URL + u)

const load = async (id) => {
  product.value = await api.getProduct(id)
  records.value = await api.priceHistory(id)
  draw()
}

const save = async () => {
  if (!form.price) return uni.showToast({ title: '请输入价格', icon: 'none' })
  await api.recordPrice(product.value.id, { price: Number(form.price), priceDate: form.date, note: form.note })
  uni.showToast({ title: '已记录', icon: 'success' })
  form.price = ''
  form.note = ''
  load(product.value.id)
}

/** 用 Canvas 2D 自绘折线，避免引入图表库 */
const draw = () => {
  const query = uni.createSelectorQuery()
  query.select('#chart').fields({ node: true, size: true }).exec((res) => {
    if (!res[0]) return
    const canvas = res[0].node
    const width = res[0].width
    const height = res[0].height
    const dpr = uni.getSystemInfoSync().pixelRatio || 2
    canvas.width = width * dpr
    canvas.height = height * dpr
    const ctx = canvas.getContext('2d')
    ctx.scale(dpr, dpr)

    const list = records.value
    ctx.clearRect(0, 0, width, height)
    if (!list.length) {
      ctx.fillStyle = '#98a1b2'
      ctx.font = '13px sans-serif'
      ctx.fillText('暂无价格记录', width / 2 - 40, height / 2)
      return
    }
    const pad = { l: 44, r: 12, t: 16, b: 26 }
    const w = width - pad.l - pad.r
    const h = height - pad.t - pad.b
    const values = list.map(r => Number(r.price))
    let min = Math.min(...values), max = Math.max(...values)
    if (min === max) { min -= 10; max += 10 }
    const span = max - min
    min -= span * 0.15; max += span * 0.15

    const x = (i) => pad.l + (list.length === 1 ? w / 2 : (i / (list.length - 1)) * w)
    const y = (v) => pad.t + h - ((v - min) / (max - min)) * h

    // 网格与 Y 轴
    ctx.strokeStyle = '#eef1f6'
    ctx.fillStyle = '#8b93a5'
    ctx.font = '10px sans-serif'
    for (let i = 0; i <= 4; i++) {
      const gy = pad.t + (h / 4) * i
      ctx.beginPath(); ctx.moveTo(pad.l, gy); ctx.lineTo(width - pad.r, gy); ctx.stroke()
      const val = max - ((max - min) / 4) * i
      ctx.fillText('¥' + Math.round(val), 4, gy + 3)
    }
    // X 轴首尾日期
    ctx.fillText(list[0].priceDate.slice(5), pad.l, height - 8)
    const last = list[list.length - 1].priceDate.slice(5)
    ctx.fillText(last, width - pad.r - 34, height - 8)

    // 面积
    const grad = ctx.createLinearGradient(0, pad.t, 0, pad.t + h)
    grad.addColorStop(0, 'rgba(58,111,242,.28)')
    grad.addColorStop(1, 'rgba(58,111,242,.02)')
    ctx.beginPath()
    ctx.moveTo(x(0), y(values[0]))
    values.forEach((v, i) => ctx.lineTo(x(i), y(v)))
    ctx.lineTo(x(values.length - 1), pad.t + h)
    ctx.lineTo(x(0), pad.t + h)
    ctx.closePath()
    ctx.fillStyle = grad
    ctx.fill()

    // 折线
    ctx.beginPath()
    values.forEach((v, i) => i === 0 ? ctx.moveTo(x(i), y(v)) : ctx.lineTo(x(i), y(v)))
    ctx.strokeStyle = '#3a6ff2'
    ctx.lineWidth = 2
    ctx.stroke()

    // 点
    values.forEach((v, i) => {
      ctx.beginPath()
      ctx.arc(x(i), y(v), 3, 0, Math.PI * 2)
      ctx.fillStyle = '#fff'
      ctx.fill()
      ctx.strokeStyle = '#3a6ff2'
      ctx.lineWidth = 2
      ctx.stroke()
    })
  })
}

onLoad((options) => load(options.id))
</script>

<style scoped>
.page { padding: 20rpx; }
.head { display: flex; gap: 20rpx; }
.cover { width: 200rpx; height: 200rpx; border-radius: 12rpx; background: #eef1f6; flex-shrink: 0; }
.base { flex: 1; min-width: 0; }
.name { font-size: 30rpx; font-weight: 600; margin-bottom: 10rpx; }
.tags { display: flex; gap: 10rpx; margin-bottom: 10rpx; }
.tag { font-size: 20rpx; padding: 2rpx 14rpx; border-radius: 20rpx; background: #f0f3f9; color: #5c667a; }
.tag.defect { background: #fff1f0; color: #e0533f; }
.prices { font-size: 24rpx; display: flex; gap: 12rpx; align-items: baseline; }
.prices .price-sell { font-size: 34rpx; }
.defect { font-size: 22rpx; color: #e0533f; margin-top: 8rpx; }
.remark { font-size: 22rpx; color: #7d8698; margin-top: 8rpx; }
.title { font-size: 28rpx; font-weight: 600; margin-bottom: 16rpx; }
.chart { width: 100%; height: 340rpx; }
.form-row { display: flex; gap: 16rpx; margin-bottom: 16rpx; }
.input { background: #f7f9fc; border-radius: 10rpx; padding: 18rpx 20rpx; font-size: 26rpx; flex: 1; margin-bottom: 16rpx; }
.btn { background: #3a6ff2; color: #fff; font-size: 28rpx; border-radius: 44rpx; }
.row { display: flex; justify-content: space-between; font-size: 24rpx; padding: 14rpx 0; border-bottom: 1rpx solid #f0f2f6; }
</style>
