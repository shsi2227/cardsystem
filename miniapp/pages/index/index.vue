<template>
  <view class="page">
    <!-- 搜索 -->
    <view class="search-bar">
      <input class="search-input" v-model="keyword" placeholder="搜索商品名 / 备注" confirm-type="search"
             @confirm="load" />
      <view class="search-btn" @click="load">搜索</view>
    </view>

    <!-- 品类筛选 -->
    <scroll-view class="chips" scroll-x>
      <view class="chip" :class="{ active: !activeCategory }" @click="setCategory('')">全部</view>
      <view v-for="c in categories" :key="c" class="chip" :class="{ active: activeCategory === c }"
            @click="setCategory(c)">{{ c }}</view>
    </scroll-view>

    <!-- 商品列表 -->
    <view class="list">
      <view v-for="p in products" :key="p.id" class="item card" :class="{ checked: isChecked(p) }" @click="toggle(p)">
        <view class="check" :class="{ on: isChecked(p) }">
          <text v-if="isChecked(p)">✓</text>
        </view>
        <image class="cover" :src="fullUrl(p.coverUrl)" mode="aspectFill" @click.stop="goDetail(p)" />
        <view class="info">
          <view class="name" @click.stop="goDetail(p)">{{ p.name }}</view>
          <view class="tags">
            <text v-if="p.category" class="tag">{{ p.category }}</text>
            <text v-if="p.hasDefect" class="tag defect">有瑕疵</text>
          </view>
          <view class="prices">
            <text>买入 <text class="price-buy">¥{{ money(p.buyPrice) }}</text></text>
            <text>卖出 <text class="price-sell">¥{{ money(p.sellPrice) }}</text></text>
            <text class="muted">×{{ p.quantity }}</text>
          </view>
          <view class="latest">
            当前价格
            <text v-if="p.latestPrice" class="price-sell">¥{{ money(p.latestPrice) }}</text>
            <text v-else class="muted">未记录</text>
            <text class="muted">{{ p.latestPriceDate }}</text>
          </view>
        </view>
      </view>
      <view v-if="!products.length" class="empty">暂无商品</view>
    </view>

    <!-- 底部操作条 -->
    <view class="bottom-bar">
      <view class="sel-count">已选 <text class="num">{{ selected.length }}</text> 件</view>
      <button class="btn" :disabled="!selected.length" @click="goPoster">生成展示图</button>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow, onPullDownRefresh } from '@dcloudio/uni-app'
import { api, BASE_URL } from '../../utils/request.js'

const products = ref([])
const categories = ref([])
const keyword = ref('')
const activeCategory = ref('')
const selected = ref([])

const money = (v) => v == null ? '-' : Number(v).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
const fullUrl = (u) => !u ? '' : (u.startsWith('http') ? u : BASE_URL + u)

const isChecked = (p) => selected.value.some(s => s.id === p.id)
const toggle = (p) => {
  const list = selected.value.filter(s => s.id !== p.id)
  if (!isChecked(p)) list.push(p)
  selected.value = list
}
const setCategory = (c) => { activeCategory.value = c; load() }

const load = async () => {
  const params = {}
  if (keyword.value) params.keyword = keyword.value
  if (activeCategory.value) params.category = activeCategory.value
  try {
    const [list, cats] = await Promise.all([api.listProducts(params), api.categories()])
    products.value = list
    categories.value = cats
    // 刷新已选商品的信息
    const map = new Map(list.map(p => [p.id, p]))
    selected.value = selected.value.map(s => map.get(s.id) || s)
  } finally {
    uni.stopPullDownRefresh()
  }
}

const goDetail = (p) => uni.navigateTo({ url: `/pages/detail/detail?id=${p.id}` })
const goPoster = () => {
  uni.setStorageSync('posterProducts', selected.value)
  uni.navigateTo({ url: '/pages/poster/poster' })
}

onShow(load)
</script>

<style scoped>
.page { padding: 20rpx 20rpx 140rpx; }
.search-bar { display: flex; gap: 16rpx; margin-bottom: 20rpx; }
.search-input { flex: 1; background: #fff; border-radius: 40rpx; padding: 18rpx 28rpx; font-size: 26rpx; }
.search-btn { padding: 0 36rpx; background: #3a6ff2; color: #fff; border-radius: 40rpx; font-size: 26rpx; display: flex; align-items: center; }
.chips { white-space: nowrap; margin-bottom: 20rpx; }
.chip { display: inline-block; padding: 12rpx 28rpx; background: #fff; border-radius: 30rpx; font-size: 24rpx; color: #5c667a; margin-right: 16rpx; }
.chip.active { background: #3a6ff2; color: #fff; }
.list { display: flex; flex-direction: column; gap: 20rpx; }
.item { display: flex; gap: 20rpx; position: relative; border: 2rpx solid transparent; }
.item.checked { border-color: #3a6ff2; }
.check {
  position: absolute; left: 12rpx; top: 12rpx; z-index: 2; width: 40rpx; height: 40rpx;
  border-radius: 50%; background: rgba(255,255,255,.9); border: 2rpx solid #d6dbe6;
  display: flex; align-items: center; justify-content: center; font-size: 24rpx; color: #fff;
}
.check.on { background: #3a6ff2; border-color: #3a6ff2; }
.cover { width: 180rpx; height: 180rpx; border-radius: 12rpx; background: #eef1f6; flex-shrink: 0; }
.info { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 8rpx; }
.name { font-size: 28rpx; font-weight: 600; }
.tags { display: flex; gap: 10rpx; }
.tag { font-size: 20rpx; padding: 2rpx 14rpx; border-radius: 20rpx; background: #f0f3f9; color: #5c667a; }
.tag.defect { background: #fff1f0; color: #e0533f; }
.prices { display: flex; gap: 20rpx; font-size: 24rpx; color: #5c667a; }
.latest { font-size: 22rpx; color: #8b93a5; display: flex; gap: 10rpx; align-items: center; }
.empty { text-align: center; color: #98a1b2; padding: 120rpx 0; }
.bottom-bar {
  position: fixed; left: 0; right: 0; bottom: 0; background: #fff; padding: 20rpx 30rpx calc(20rpx + env(safe-area-inset-bottom));
  display: flex; align-items: center; gap: 24rpx; box-shadow: 0 -6rpx 20rpx rgba(30,45,80,.08);
}
.sel-count { font-size: 26rpx; color: #5c667a; }
.sel-count .num { color: #3a6ff2; font-weight: 700; font-size: 32rpx; }
.btn { flex: 1; background: #3a6ff2; color: #fff; font-size: 28rpx; border-radius: 44rpx; }
</style>
