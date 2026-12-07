<template>
  <el-config-provider>
    <Login v-if="!loggedIn" @login="onLogin" />
    <div v-else class="app-shell">
      <header class="app-header">
        <div class="brand">
          <div class="logo"><el-icon><Goods /></el-icon></div>
          <div>
            <h1>物品管理</h1>
            <p class="sub">进销存 · 价格追踪 · 一键出图</p>
          </div>
        </div>
        <nav class="tabs">
          <div v-for="t in tabs" :key="t.key" class="tab" :class="{ active: tab === t.key }" @click="tab = t.key">
            <el-icon><component :is="t.icon" /></el-icon>
            <span>{{ t.label }}</span>
            <span v-if="t.key === 'poster' && selected.length" class="badge">{{ selected.length }}</span>
          </div>
          <div v-if="canManage" class="tab" :class="{ active: tab === 'sys' }" @click="openSys">
            <el-icon><Setting /></el-icon>
            <span>系统管理</span>
          </div>
        </nav>
        <div class="bg-picker" title="自定义页面背景色">
          <el-color-picker v-model="bgColor" :predefine="presetBg" size="small" />
          <span>背景</span>
        </div>
        <div class="user-box">
          <span class="username">{{ displayName }}</span>
          <el-button link class="logout-btn" @click="logout">退出</el-button>
        </div>
      </header>

      <main class="app-body">
        <ProductManager v-show="tab === 'list'"
                        :selected="selected"
                        @update:selected="onSelect"
                        @go-poster="tab = 'poster'" />
        <PriceBoard v-if="tab === 'price'" @go-poster="tab = 'poster'" />
        <PosterMaker v-if="tab === 'poster'" :selected="selected" @back="tab = 'list'" />
        <div v-if="tab === 'sys'" class="panel">
          <el-tabs v-model="sysTab">
            <el-tab-pane v-if="hasPerm('system:user')" label="用户管理" name="user">
              <UserManager />
            </el-tab-pane>
            <el-tab-pane v-if="hasPerm('system:role')" label="角色管理" name="role">
              <RoleManager />
            </el-tab-pane>
          </el-tabs>
        </div>
      </main>
    </div>
  </el-config-provider>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { Goods, List, TrendCharts, Picture, Setting } from '@element-plus/icons-vue'
import Login from './components/Login.vue'
import ProductManager from './components/ProductManager.vue'
import PriceBoard from './components/PriceBoard.vue'
import PosterMaker from './components/PosterMaker.vue'
import UserManager from './components/UserManager.vue'
import RoleManager from './components/RoleManager.vue'
import { isLoggedIn, getUser, clearAuth, hasPerm } from './utils/auth'

const loggedIn = ref(isLoggedIn())
const user = ref(getUser())
const tab = ref('list')
const sysTab = ref('user')
const selected = ref([])

const bgColor = ref(localStorage.getItem('app-bg') || '#f4f6fa')
const presetBg = ['#f4f6fa', '#ffffff', '#fdf6ec', '#eef7ee', '#eef3fb', '#f7f0f7', '#f9f0f0', '#1f2a44']
const applyBg = (c) => {
  document.body.style.backgroundColor = c
  localStorage.setItem('app-bg', c)
}
watch(bgColor, applyBg)
onMounted(() => applyBg(bgColor.value))

const tabs = [
  { key: 'list', label: '物品库', icon: List },
  { key: 'price', label: '价格走势', icon: TrendCharts },
  { key: 'poster', label: '生成展示图', icon: Picture }
]

const displayName = computed(() => user.value?.nickname || user.value?.username || '')
const canManage = computed(() => hasPerm('system:user') || hasPerm('system:role'))

const onSelect = (val) => { selected.value = val }

function openSys() {
  tab.value = 'sys'
  sysTab.value = hasPerm('system:user') ? 'user' : 'role'
}

function onLogin() {
  user.value = getUser()
  loggedIn.value = true
}

function logout() {
  clearAuth()
  loggedIn.value = false
  tab.value = 'list'
}
</script>

<style scoped>
.user-box { display: flex; align-items: center; gap: 10px; margin-left: 16px; }
.username { font-size: 13px; opacity: .85; max-width: 120px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.logout-btn { color: #fff; opacity: .8; }
.logout-btn:hover { opacity: 1; }
</style>
