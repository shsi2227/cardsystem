<template>
  <div>
    <div class="toolbar">
      <el-button type="primary" @click="openForm()"><el-icon><Plus /></el-icon>新增用户</el-button>
    </div>

    <el-table :data="users" style="width:100%">
      <el-table-column prop="username" label="用户名" min-width="120" />
      <el-table-column prop="nickname" label="昵称" min-width="120" />
      <el-table-column label="角色" min-width="160">
        <template #default="{ row }">
          <el-tag v-for="r in row.roleNames" :key="r" size="small" style="margin-right:4px">{{ r }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
            {{ row.status === 1 ? '启用' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" width="170" />
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="openForm(row)">编辑</el-button>
          <el-button link type="warning" size="small" @click="resetPwd(row)">重置密码</el-button>
          <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="visible" :title="form.id ? '编辑用户' : '新增用户'" width="480px" destroy-on-close>
      <el-form :model="form" label-width="80px">
        <el-form-item label="用户名">
          <el-input v-model="form.username" :disabled="!!form.id" placeholder="登录账号" />
        </el-form-item>
        <el-form-item v-if="!form.id" label="密码">
          <el-input v-model="form.password" type="password" placeholder="留空则默认 123456" show-password />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="form.nickname" placeholder="显示名称" />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.roleIds" multiple placeholder="选择角色" style="width:100%">
            <el-option v-for="r in roles" :key="r.id" :label="r.roleName" :value="r.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0"
                     active-text="启用" inactive-text="禁用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import api from '../api'

const users = ref([])
const roles = ref([])
const visible = ref(false)
const saving = ref(false)
const form = reactive({})

async function load() {
  const [us, rs] = await Promise.all([api.listUsers(), api.listRoles()])
  users.value = us
  roles.value = rs
}

function openForm(row) {
  Object.assign(form, row ? {
    id: row.id, username: row.username, nickname: row.nickname,
    status: row.status, roleIds: row.roleIds || [], password: ''
  } : {
    id: null, username: '', nickname: '', status: 1, roleIds: [], password: ''
  })
  visible.value = true
}

async function save() {
  if (!form.username) return ElMessage.warning('请输入用户名')
  saving.value = true
  try {
    const data = { nickname: form.nickname, status: form.status, roleIds: form.roleIds }
    if (form.id) {
      await api.updateUser(form.id, data)
    } else {
      data.username = form.username
      if (form.password) data.password = form.password
      await api.createUser(data)
    }
    ElMessage.success('保存成功')
    visible.value = false
    await load()
  } finally { saving.value = false }
}

async function resetPwd(row) {
  try {
    const { value } = await ElMessageBox.prompt(
      `为「${row.username}」设置新密码（留空则重置为 123456）`, '重置密码',
      { inputType: 'password', confirmButtonText: '确定', cancelButtonText: '取消' })
    await api.resetPassword(row.id, { password: value || '' })
    ElMessage.success('密码已重置')
  } catch (e) { /* 取消 */ }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除用户「${row.username}」？`, '删除确认', { type: 'warning' })
  } catch (e) { return }
  await api.deleteUser(row.id)
  ElMessage.success('已删除')
  await load()
}

onMounted(load)
</script>
