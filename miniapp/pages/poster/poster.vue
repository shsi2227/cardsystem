<template>
  <view class="page">
    <view v-if="!list.length" class="empty">
      还没有勾选商品，请回到「商品库」勾选后再生成
    </view>

    <block v-else>
      <view class="card">
        <view class="title">展示字段</view>
        <view class="fields">
          <view v-for="f in fieldOptions" :key="f.key" class="field" :class="{ on: fields.includes(f.key) }"
                @click="toggleField(f.key)">{{ f.label }}</view>
        </view>
        <view class="form-row">
          <input class="input" v-model="poster.title" placeholder="海报标题" />
          <input class="input" v-model="poster.contact" placeholder="联系方式（可选）" />
        </view>
        <button class="btn" @click="generate">生成并保存到相册</button>
      </view>

      <view class="card" style="margin-top:20rpx">
        <view class="title">预览（{{ list.length }} 件）</view>
        <canvas type="2d" id="poster" class="poster-canvas" :style="{ height: canvasHeight + 'px' }"></canvas>
      </view>
    </block>
  </view>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { onShow, onReady } from '@dcloudio/uni-app'
import { BASE_URL } from '../../utils/request.js'

const list = ref([])
const fields = ref(['image', 'name', 'category', 'sellPrice', 'quantity', 'defect', 'latestPrice'])
const poster = reactive({ title: '精选好物 · 现货发售', contact: '' })
const canvasHeight = ref(600)
const fieldOptions = [
  { key: 'image', label: '图片' }, { key: 'index', label: '序号' }, { key: 'name', label: '名称' },
  { key: 'category', label: '品类' }, { key: 'buyPrice', label: '买入价' }, { key: 'sellPrice', label: '卖出价' },
  { key: 'latestPrice', label: '当前价' }, { key: 'quantity', label: '数量' },
  { key: 'defect', label: '瑕疵' }, { key: 'remark', label: '备注' }
]
const toggleField = (k) => {
  if (k === 'name') return
  fields.value = fields.value.includes(k) ? fields.value.filter(x => x !== k) : [...fields.value, k]
  draw()
}

const money = (v) => v == null ? '-' : Number(v).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
const fullUrl = (u) => !u ? '' : (u.startsWith('http') ? u : BASE_URL + u)
const show = (k) => fields.value.includes(k)

let canvasNode = null
let ctx = null
let dpr = 2

const initCanvas = () => {
  return new Promise((resolve) => {
    uni.createSelectorQuery().select('#poster').fields({ node: true, size: true }).exec((res) => {
      if (!res[0]) return resolve(null)
      canvasNode = res[0].node
      ctx = canvasNode.getContext('2d')
      dpr = uni.getSystemInfoSync().pixelRatio || 2
      resolve(res[0])
    })
  })
}

/** 加载图片，返回可绘制对象 */
const loadImage = (url) => new Promise((resolve) => {
  if (!url) return resolve(null)
  const img = canvasNode.createImage()
  img.onload = () => resolve(img)
  img.onerror = () => resolve(null)
  img.src = url
})

/** 计算行高：图片 100，文字按行数累加 */
const rowHeight = (p) => {
  let lines = 1
  if (show('category') || show('quantity') || show('defect')) lines += 1
  if (show('remark') && p.remark) lines += 1
  return Math.max(104, 20 + lines * 20 + 34)
}

const draw = async () => {
  if (!list.value.length) return
  const box = await initCanvas()
  if (!box) return
  const width = box.width
  const rowH = list.value.map(rowHeight)
  const headH = 118
  const footH = poster.contact ? 96 : 54
  const total = headH + rowH.reduce((a, b) => a + b, 0) + footH

  canvasHeight.value = total
  await new Promise(r => setTimeout(r, 50))
  canvasNode.width = width * dpr
  canvasNode.height = total * dpr
  ctx.scale(dpr, dpr)

  // 背景
  ctx.fillStyle = '#ffffff'
  ctx.fillRect(0, 0, width, total)

  // 头部
  const grad = ctx.createLinearGradient(0, 0, width, headH)
  grad.addColorStop(0, '#1f2a44')
  grad.addColorStop(1, '#33457a')
  ctx.fillStyle = grad
  ctx.fillRect(0, 0, width, headH)
  ctx.fillStyle = '#ffffff'
  ctx.font = 'bold 22px sans-serif'
  ctx.fillText(poster.title || '精选商品', 20, 48)
  ctx.fillStyle = 'rgba(255,255,255,.7)'
  ctx.font = '12px sans-serif'
  ctx.fillText(`共 ${list.value.length} 件 · 实拍现货 · 价格可议`, 20, 76)

  // 商品行
  let y = headH
  const images = await Promise.all(list.value.map(p => loadImage(fullUrl(p.coverUrl))))
  list.value.forEach((p, i) => {
    const h = rowH[i]
    let x = 20
    if (show('image') && images[i]) {
      ctx.drawImage(images[i], x, y + 12, 100, 100)
      ctx.strokeStyle = '#eef1f6'
      ctx.strokeRect(x, y + 12, 100, 100)
    }
    x = show('image') ? 136 : 20

    ctx.fillStyle = '#1c2230'
    ctx.font = 'bold 16px sans-serif'
    ctx.fillText((show('index') ? `${i + 1}. ` : '') + p.name, x, y + 34, width - x - 20)

    let ty = y + 58
    ctx.font = '12px sans-serif'
    ctx.fillStyle = '#5d6779'
    const meta = []
    if (show('category') && p.category) meta.push('品类 ' + p.category)
    if (show('quantity')) meta.push('数量 ' + p.quantity)
    if (show('defect')) meta.push(p.hasDefect ? '瑕疵：' + (p.defectDesc || '有') : '瑕疵：无')
    if (meta.length) { ctx.fillText(meta.join('   '), x, ty, width - x - 20); ty += 18 }

    if (show('remark') && p.remark) {
      ctx.fillStyle = '#7d8698'
      ctx.fillText(p.remark, x, ty, width - x - 20)
      ty += 18
    }

    // 价格
    const prices = []
    if (show('sellPrice')) prices.push('¥' + money(p.sellPrice))
    if (show('buyPrice')) prices.push('进货 ¥' + money(p.buyPrice))
    if (show('latestPrice') && p.latestPrice) prices.push('当前 ¥' + money(p.latestPrice))
    if (prices.length) {
      ctx.fillStyle = '#e0533f'
      ctx.font = 'bold 20px sans-serif'
      ctx.fillText(prices[0], x, ty + 14)
      if (prices.length > 1) {
        ctx.fillStyle = '#8b93a5'
        ctx.font = '12px sans-serif'
        ctx.fillText(prices.slice(1).join('   '), x + ctx.measureText(prices[0]).width + 60, ty + 12)
      }
    }
    // 分割线
    ctx.strokeStyle = '#eaeef5'
    ctx.beginPath()
    ctx.moveTo(20, y + h)
    ctx.lineTo(width - 20, y + h)
    ctx.stroke()
    y += h
  })

  // 联系方式
  if (poster.contact) {
    ctx.fillStyle = '#fff4e6'
    ctx.fillRect(16, y + 8, width - 32, 44)
    ctx.fillStyle = '#b4651a'
    ctx.font = 'bold 14px sans-serif'
    ctx.textAlign = 'center'
    ctx.fillText(poster.contact, width / 2, y + 36)
    ctx.textAlign = 'left'
    y += 52
  }
  ctx.fillStyle = '#98a1b2'
  ctx.font = '11px sans-serif'
  ctx.textAlign = 'center'
  ctx.fillText(new Date().toLocaleDateString('zh-CN'), width / 2, total - 18)
  ctx.textAlign = 'left'
}

const generate = async () => {
  await draw()
  uni.showLoading({ title: '生成中' })
  try {
    const { tempFilePath } = await uni.canvasToTempFilePath({
      canvas: canvasNode,
      destWidth: canvasNode.width,
      destHeight: canvasNode.height,
      fileType: 'png'
    })
    await uni.saveImageToPhotosAlbum({ filePath: tempFilePath })
    uni.showToast({ title: '已保存到相册', icon: 'success' })
  } catch (e) {
    if (String(e.errMsg || '').includes('auth')) {
      uni.showModal({
        title: '需要相册权限',
        content: '请在设置中允许保存到相册',
        confirmText: '去设置',
        success: (r) => r.confirm && uni.openSetting()
      })
    } else {
      uni.showToast({ title: '生成失败', icon: 'none' })
    }
  } finally {
    uni.hideLoading()
  }
}

onShow(() => {
  list.value = uni.getStorageSync('posterProducts') || []
  if (list.value.length) setTimeout(draw, 200)
})
</script>

<style scoped>
.page { padding: 20rpx; }
.empty { text-align: center; color: #98a1b2; padding: 200rpx 40rpx; }
.title { font-size: 28rpx; font-weight: 600; margin-bottom: 16rpx; }
.fields { display: flex; flex-wrap: wrap; gap: 16rpx; margin-bottom: 20rpx; }
.field { padding: 10rpx 24rpx; border-radius: 30rpx; background: #f0f3f9; color: #5c667a; font-size: 24rpx; }
.field.on { background: #3a6ff2; color: #fff; }
.form-row { display: flex; gap: 16rpx; margin-bottom: 20rpx; }
.input { flex: 1; background: #f7f9fc; border-radius: 10rpx; padding: 16rpx 20rpx; font-size: 26rpx; }
.btn { background: #3a6ff2; color: #fff; font-size: 28rpx; border-radius: 44rpx; }
.poster-canvas { width: 100%; background: #fff; }
</style>
