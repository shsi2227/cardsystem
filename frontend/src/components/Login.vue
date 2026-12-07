<template>
  <div class="login-wrap">
    <div class="login-card">
      <div class="login-logo"><el-icon><Goods /></el-icon></div>
      <h1>物品管理</h1>
      <p class="login-sub">进销存 · 价格追踪 · 一键出图</p>
      <el-form @submit.prevent>
        <el-form-item>
          <el-input v-model="form.username" placeholder="用户名" size="large" :prefix-icon="User" />
        </el-form-item>
        <el-form-item>
          <el-input v-model="form.password" type="password" placeholder="密码" size="large"
                    show-password :prefix-icon="Lock" @keyup.enter="submit" />
        </el-form-item>
        <el-button type="primary" size="large" style="width:100%" :loading="loading" @click="submit">
          登 录
        </el-button>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { Goods, User, Lock } from '@element-plus/icons-vue'
import api from '../api'
import { setToken, setUser, setPerms } from '../utils/auth'

const emit = defineEmits(['login'])
const loading = ref(false)
const form = reactive({ username: '', password: '' })

async function submit() {
  if (!form.username || !form.password) return ElMessage.warning('请输入用户名和密码')
  loading.value = true
  try {
    const res = await api.login(form)
    setToken(res.token)
    setUser(res.userInfo)
    setPerms(res.perms)
    ElMessage.success('登录成功')
    emit('login')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-wrap {
  height: 100vh; display: grid; place-items: center;
  background: linear-gradient(135deg, #1f2a44, #33457a);
}
.login-card {
  width: 340px; padding: 36px 32px; border-radius: 18px; background: #fff;
  box-shadow: 0 20px 60px rgba(0, 0, 0, .3); text-align: center;
}
.login-logo { font-size: 42px; color: #3a6ff2; }
.login-card h1 { margin: 12px 0 4px; font-size: 22px; }
.login-sub { margin: 0 0 24px; font-size: 12px; color: #8b93a5; }
</style>
