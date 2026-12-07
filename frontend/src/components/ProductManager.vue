<template>
  <div>
    <!-- 筛选栏 -->
    <div class="panel toolbar">
      <el-input v-model="query.keyword" placeholder="搜索物品名 / 备注" clearable class="grow"
                @keyup.enter="load" @clear="load">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="query.category" placeholder="全部品类" clearable style="width: 160px" @change="load">
        <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
      </el-select>
      <el-select v-model="query.defect" placeholder="瑕疵" clearable style="width: 120px" @change="load">
        <el-option label="有瑕疵" value="1" />
        <el-option label="无瑕疵" value="0" />
      </el-select>
      <el-select v-model="query.sort" style="width: 150px" @change="load">
        <el-option label="最近更新" value="updatedAt,desc" />
        <el-option label="卖出价从高到低" value="sellPrice,desc" />
        <el-option label="卖出价从低到高" value="sellPrice,asc" />
        <el-option label="数量最多" value="quantity,desc" />
        <el-option label="名称排序" value="name,asc" />
      </el-select>
      <el-button v-if="hasPerm('product:add')" type="primary" @click="openForm()"><el-icon><Plus /></el-icon>新增物品</el-button>
      <el-button type="danger" plain :disabled="!selected.length" @click="$emit('go-poster')">
        <el-icon><Picture /></el-icon>生成展示图 ({{ selected.length }})
      </el-button>
    </div>

    <!-- 批量操作 -->
    <div class="toolbar" style="margin-bottom:12px">
      <el-checkbox :model-value="allChecked" :indeterminate="someChecked" @change="toggleAll">
        全选当前结果（{{ products.length }} 件）
      </el-checkbox>
      <span v-if="selected.length" class="muted">已选 {{ selected.length }} 件，可到「生成展示图」勾选字段出图</span>
    </div>

    <!-- 物品卡片 -->
    <div v-if="products.length" class="card-grid">
      <div v-for="p in products" :key="p.id" class="p-card" :class="{ checked: isChecked(p) }">
        <div class="p-cover" @click="toggle(p)">
          <img v-if="p.coverUrl" :src="p.coverUrl" :alt="p.name" loading="lazy" />
          <div v-else class="noimg"><el-icon><Picture /></el-icon></div>
          <div class="p-check" @click.stop>
            <el-checkbox :model-value="isChecked(p)" size="large" @change="toggle(p)" />
          </div>
          <div class="p-tags">
            <span v-if="p.category" class="tag">{{ p.category }}</span>
            <span v-if="p.hasDefect" class="tag defect">有瑕疵</span>
          </div>
        </div>
        <div class="p-body">
          <div class="p-name">{{ p.name }}</div>
          <div class="p-prices">
            <span>买入 <b class="price-buy">¥{{ money(p.buyPrice) }}</b></span>
            <span>卖出 <b class="price-sell">¥{{ money(p.sellPrice) }}</b></span>
            <span class="muted">×{{ p.quantity }}</span>
          </div>
          <div class="p-latest">
            <span>当前价格</span>
            <span v-if="p.latestPrice"><b>¥{{ money(p.latestPrice) }}</b> · {{ p.latestPriceDate }}</span>
            <span v-else class="muted">未记录</span>
          </div>
          <div class="p-actions">
            <el-button v-if="hasPerm('product:price')" size="small" @click="openPrice(p)"><el-icon><TrendCharts /></el-icon>价格</el-button>
            <el-button v-if="hasPerm('product:edit')" size="small" @click="openForm(p)"><el-icon><Edit /></el-icon>编辑</el-button>
            <el-button v-if="hasPerm('product:delete')" size="small" type="danger" plain @click="remove(p)"><el-icon><Delete /></el-icon>删除</el-button>
          </div>
        </div>
      </div>
    </div>
    <div v-else class="panel empty">
      <el-icon style="font-size:48px"><Box /></el-icon>
      <p>没有找到物品，试试调整筛选条件或新增物品</p>
    </div>

    <!-- 新增/编辑 -->
    <el-dialog v-model="formVisible" :title="form.id ? '编辑物品' : '新增物品'" width="560px"
               :fullscreen="isMobile" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px" label-position="top">
        <div class="form-grid">
          <el-form-item label="物品图片">
            <el-upload class="cover-uploader" :show-file-list="false" :http-request="doUpload"
                      accept="image/*" list-type="picture-card">
              <img v-if="form.coverUrl" :src="form.coverUrl" class="cover-img" />
              <div v-else class="cover-placeholder">
                <el-icon><Plus /></el-icon><span>上传图片</span>
              </div>
            </el-upload>
          </el-form-item>
          <div class="form-grid-col">
            <el-form-item label="物品名称" prop="name">
              <el-input v-model="form.name" placeholder="例如：iPhone 13 128G 星光色" />
            </el-form-item>
            <el-form-item label="品类" prop="category">
              <el-select v-model="form.category" filterable allow-create default-first-option
                         placeholder="选择或输入新品类" style="width:100%">
                <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
              </el-select>
            </el-form-item>
          </div>
        </div>

        <div class="form-grid-3">
          <el-form-item label="买入价格 (¥)" prop="buyPrice">
            <el-input-number v-model="form.buyPrice" :min="0" :precision="2" :step="10" style="width:100%" />
          </el-form-item>
          <el-form-item label="卖出价格 (¥)" prop="sellPrice">
            <el-input-number v-model="form.sellPrice" :min="0" :precision="2" :step="10" style="width:100%" />
          </el-form-item>
          <el-form-item label="数量" prop="quantity">
            <el-input-number v-model="form.quantity" :min="0" :step="1" style="width:100%" />
          </el-form-item>
        </div>

        <el-form-item label="是否有瑕疵">
          <el-switch v-model="form.hasDefect" active-text="有瑕疵" inactive-text="无瑕疵" />
        </el-form-item>
        <el-form-item v-if="form.hasDefect" label="瑕疵描述">
          <el-input v-model="form.defectDesc" type="textarea" :rows="2" placeholder="例如：边框细微划痕、屏幕有一处压伤" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="成色、来源、配件、渠道等" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <!-- 价格记录 -->
    <PriceDialog v-model="priceVisible" :product="priceProduct" @saved="load" />
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus, Picture, Edit, Delete, TrendCharts, Box } from '@element-plus/icons-vue'
import api from '../api'
import { hasPerm } from '../utils/auth'
import PriceDialog from './PriceDialog.vue'

const props = defineProps({ selected: { type: Array, default: () => [] } })
const emit = defineEmits(['update:selected', 'go-poster'])

const products = ref([])
const categories = ref([])
const query = reactive({ keyword: '', category: '', defect: '', sort: 'updatedAt,desc' })

const money = (v) => v == null ? '-' : Number(v).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })

const isChecked = (p) => props.selected.some(s => s.id === p.id)
const toggle = (p) => {
  const list = props.selected.filter(s => s.id !== p.id)
  if (!isChecked(p)) list.push(p)
  emit('update:selected', list)
}
const allChecked = computed(() => products.value.length > 0 && products.value.every(isChecked))
const someChecked = computed(() => products.value.some(isChecked) && !allChecked.value)
const toggleAll = (val) => {
  if (val) {
    const merged = [...props.selected]
    products.value.forEach(p => { if (!merged.some(s => s.id === p.id)) merged.push(p) })
    emit('update:selected', merged)
  } else {
    const ids = new Set(products.value.map(p => p.id))
    emit('update:selected', props.selected.filter(s => !ids.has(s.id)))
  }
}

const load = async () => {
  try {
    const params = { sort: query.sort }
    if (query.keyword) params.keyword = query.keyword
    if (query.category) params.category = query.category
    if (query.defect !== '') params.hasDefect = query.defect === '1'
    const [list, cats] = await Promise.all([api.listProducts(params), api.categories()])
    products.value = list
    categories.value = cats
    // 已选中的物品信息同步刷新
    const map = new Map(list.map(p => [p.id, p]))
    emit('update:selected', props.selected.map(s => map.get(s.id) || s))
  } catch (e) { /* 已由拦截器提示 */ }
}

/* ---------- 新增 / 编辑 ---------- */
const formVisible = ref(false)
const saving = ref(false)
const formRef = ref()
const form = reactive({})
const rules = {
  name: [{ required: true, message: '请输入物品名称', trigger: 'blur' }],
  category: [{ required: true, message: '请选择或输入品类', trigger: 'change' }]
}
const isMobile = computed(() => window.innerWidth < 640)

const openForm = (p) => {
  Object.assign(form, p ? JSON.parse(JSON.stringify(p)) : {
    id: null, name: '', category: '', coverUrl: '', buyPrice: null, sellPrice: null,
    quantity: 1, hasDefect: false, defectDesc: '', remark: ''
  })
  formVisible.value = true
}

const doUpload = async ({ file }) => {
  try {
    const data = await api.upload(file)
    form.coverUrl = data.url
    ElMessage.success('图片上传成功')
  } catch (e) {
    ElMessage.error('上传失败')
  }
}

const submit = () => {
  formRef.value.validate(async (ok) => {
    if (!ok) return
    saving.value = true
    try {
      if (form.id) await api.updateProduct(form.id, form)
      else await api.createProduct(form)
      ElMessage.success('保存成功')
      formVisible.value = false
      await load()
    } finally { saving.value = false }
  })
}

const remove = (p) => {
  ElMessageBox.confirm(`确定删除「${p.name}」？该物品的价格记录也会一并删除`, '删除确认', { type: 'warning' })
    .then(async () => {
      await api.deleteProduct(p.id)
      emit('update:selected', props.selected.filter(s => s.id !== p.id))
      ElMessage.success('已删除')
      await load()
    }).catch(() => {})
}

/* ---------- 价格 ---------- */
const priceVisible = ref(false)
const priceProduct = ref(null)
const openPrice = (p) => { priceProduct.value = p; priceVisible.value = true }

onMounted(load)
</script>

<style scoped>
.cover-uploader :deep(.el-upload--picture-card) { width: 148px; height: 148px; border-radius: 12px; }
.cover-img { width: 100%; height: 100%; object-fit: cover; border-radius: 12px; }
.cover-placeholder { display: flex; flex-direction: column; gap: 6px; align-items: center; color: #9aa3b5; font-size: 12px; }
.form-grid { display: flex; gap: 18px; }
.form-grid-col { flex: 1; display: flex; flex-direction: column; gap: 2px; }
.form-grid-3 { display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px; }
@media (max-width: 640px) {
  .form-grid { flex-direction: column; }
  .form-grid-3 { grid-template-columns: 1fr; gap: 0; }
}
</style>
