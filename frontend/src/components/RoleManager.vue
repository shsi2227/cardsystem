<template>
  <div>
    <div class="toolbar">
      <el-button type="primary" @click="openForm()"><el-icon><Plus /></el-icon>新增角色</el-button>
    </div>

    <el-table :data="roles" style="width:100%">
      <el-table-column prop="roleName" label="角色名" min-width="120" />
      <el-table-column prop="roleKey" label="标识" min-width="100" />
      <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip />
      <el-table-column label="权限数" width="90">
        <template #default="{ row }">{{ row.menuIds?.length || 0 }}</template>
      </el-table-column>
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="openForm(row)">编辑</el-button>
          <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="visible" :title="form.id ? '编辑角色' : '新增角色'" width="520px" destroy-on-close>
      <el-form :model="form" label-width="80px">
        <el-form-item label="角色名">
          <el-input v-model="form.roleName" placeholder="如：运营专员" />
        </el-form-item>
        <el-form-item label="标识">
          <el-input v-model="form.roleKey" :disabled="!!form.id" placeholder="如：operator（唯一）" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" />
        </el-form-item>
        <el-form-item label="权限">
          <el-checkbox-group v-model="form.menuIds" class="perm-group">
            <el-checkbox v-for="m in menus" :key="m.id" :value="m.id">
              {{ m.menuName }} <span class="muted">({{ m.perms }})</span>
            </el-checkbox>
          </el-checkbox-group>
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

const roles = ref([])
const menus = ref([])
const visible = ref(false)
const saving = ref(false)
const form = reactive({})

async function load() {
  const [rs, ms] = await Promise.all([api.listRoles(), api.listMenus()])
  roles.value = rs
  menus.value = ms
}

function openForm(row) {
  Object.assign(form, row ? {
    id: row.id, roleName: row.roleName, roleKey: row.roleKey,
    remark: row.remark, menuIds: row.menuIds || []
  } : {
    id: null, roleName: '', roleKey: '', remark: '', menuIds: []
  })
  visible.value = true
}

async function save() {
  if (!form.roleName) return ElMessage.warning('请输入角色名')
  if (!form.roleKey) return ElMessage.warning('请输入角色标识')
  saving.value = true
  try {
    const data = { roleName: form.roleName, remark: form.remark, menuIds: form.menuIds }
    if (form.id) {
      await api.updateRole(form.id, data)
    } else {
      data.roleKey = form.roleKey
      await api.createRole(data)
    }
    ElMessage.success('保存成功')
    visible.value = false
    await load()
  } finally { saving.value = false }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除角色「${row.roleName}」？`, '删除确认', { type: 'warning' })
  } catch (e) { return }
  await api.deleteRole(row.id)
  ElMessage.success('已删除')
  await load()
}

onMounted(load)
</script>

<style scoped>
.perm-group { display: flex; flex-direction: column; gap: 6px; align-items: flex-start; }
</style>
