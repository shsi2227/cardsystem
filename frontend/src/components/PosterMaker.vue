<template>
  <div>
    <div class="toolbar" style="margin-bottom:14px">
      <el-button @click="$emit('back')"><el-icon><ArrowLeft /></el-icon>返回选品</el-button>
      <span class="muted">已选 {{ selected.length }} 件物品，图片按行列拼接，字段显示在图片下方，可叠加全图水印</span>
    </div>

    <div v-if="!selected.length" class="panel empty">
      <el-icon style="font-size:48px"><ShoppingCart /></el-icon>
      <p>还没有勾选物品，请先到「物品库」勾选要展示的物品</p>
    </div>

    <div v-else class="poster-layout">
      <!-- 左侧控制 -->
      <div class="panel">
        <h3 class="sec-title">版式</h3>
        <div class="row3">
          <el-form-item label="列数">
            <el-input-number v-model="grid.cols" :min="1" :max="6" :step="1" size="small" style="width:100%" />
          </el-form-item>
          <el-form-item label="行数">
            <el-input-number v-model="grid.rows" :min="1" :max="6" :step="1" size="small" style="width:100%" />
          </el-form-item>
          <el-form-item label="间距(px)">
            <el-input-number v-model="grid.gap" :min="0" :max="40" :step="2" size="small" style="width:100%" />
          </el-form-item>
        </div>
        <p class="muted" style="font-size:12px;line-height:1.6;margin:0 0 4px">
          当前为 {{ grid.cols }} 列 × {{ grid.rows }} 行，最多展示 {{ grid.cols * grid.rows }} 件
          <template v-if="shown.length < selected.length">（已选 {{ selected.length }} 件，仅显示前 {{ shown.length }} 件）</template>
        </p>

        <el-divider />

        <h3 class="sec-title">图片下方字段</h3>
        <el-checkbox-group v-model="fields" class="field-group">
          <el-checkbox v-for="f in fieldOptions" :key="f.key" :value="f.key" :disabled="f.lock">
            {{ f.label }}<span v-if="f.lock" class="muted" style="font-size:11px">（必选）</span>
          </el-checkbox>
        </el-checkbox-group>

        <el-divider />

        <h3 class="sec-title">全图水印</h3>
        <div class="wm-row">
          <div class="wm-col grow">
            <label class="lbl">水印文字</label>
            <el-input v-model="watermark.text" maxlength="20" placeholder="留空则不显示水印" clearable />
          </div>
        </div>
        <div class="wm-row">
          <div class="wm-col">
            <label class="lbl">颜色</label>
            <el-color-picker v-model="watermark.color" />
          </div>
          <div class="wm-col grow">
            <label class="lbl">不透明度 {{ Math.round(watermark.opacity * 100) }}%</label>
            <el-slider v-model="watermark.opacity" :min="0.05" :max="0.6" :step="0.05" />
          </div>
        </div>

        <div class="toolbar" style="margin:8px 0 0">
          <el-button type="primary" :loading="generating" @click="download">
            <el-icon><Download /></el-icon>生成并下载图片
          </el-button>
          <el-button @click="copyImage" :loading="copying">复制图片</el-button>
        </div>

        <el-divider />
        <h3 class="sec-title">已选物品（{{ selected.length }}）</h3>
        <div class="sel-list">
          <div v-for="(p, i) in selected" :key="p.id" class="sel-item">
            <img v-if="p.coverUrl" :src="p.coverUrl" />
            <span class="idx">{{ i + 1 }}</span>
            <span class="nm">{{ p.name }}</span>
            <el-icon class="del" @click="remove(p)"><Close /></el-icon>
          </div>
        </div>
      </div>

      <!-- 右侧预览 -->
      <div class="poster-stage">
        <div class="poster" ref="posterRef">
          <div class="poster-grid" :style="gridStyle">
            <div v-for="(p, i) in shown" :key="p.id" class="cell" :style="cellStyle">
              <div class="cell-img">
                <img v-if="p.coverUrl" :src="p.coverUrl" crossorigin="anonymous" />
                <div v-else class="cell-noimg"><el-icon><Picture /></el-icon></div>
                <span class="cell-index">{{ i + 1 }}</span>
              </div>
              <div class="cell-cap">
                <div v-if="show('name')" class="cap-name">{{ p.name }}</div>
                <div v-if="show('category') && p.category" class="cap-line">{{ p.category }}</div>
                <div class="cap-prices">
                  <span v-if="show('sellPrice')" class="cap-sell">¥{{ money(p.sellPrice) }}</span>
                  <span v-if="show('buyPrice')" class="cap-sub">进 ¥{{ money(p.buyPrice) }}</span>
                  <span v-if="show('latestPrice') && p.latestPrice" class="cap-sub">现 ¥{{ money(p.latestPrice) }}</span>
                </div>
                <div v-if="show('quantity')" class="cap-line">数量 ×{{ p.quantity }}</div>
                <div v-if="show('defect')" class="cap-line cap-defect">
                  {{ p.hasDefect ? '瑕疵' + (p.defectDesc ? `：${p.defectDesc}` : '') : '无瑕疵' }}
                </div>
                <div v-if="show('remark') && p.remark" class="cap-line">{{ p.remark }}</div>
              </div>
            </div>
          </div>

          <div v-if="watermark.text" class="wm-layer">
            <div class="wm-grid">
              <span v-for="i in wmCount" :key="i" class="wm-item" :style="wmStyle">{{ watermark.text }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Download, ArrowLeft, Close, ShoppingCart, Picture } from '@element-plus/icons-vue'
import html2canvas from 'html2canvas'

const props = defineProps({ selected: { type: Array, default: () => [] } })
const emit = defineEmits(['back', 'update:selected'])

const posterRef = ref()
const generating = ref(false)
const copying = ref(false)

const fields = ref(['name', 'category', 'sellPrice', 'quantity', 'defect'])
const grid = reactive({ cols: 2, rows: 3, gap: 14 })
const watermark = reactive({ text: '', color: '#c9cfda', opacity: 0.2 })

const fieldOptions = [
  { key: 'name', label: '名称', lock: true },
  { key: 'category', label: '品类' },
  { key: 'buyPrice', label: '买入价' },
  { key: 'sellPrice', label: '卖出价' },
  { key: 'latestPrice', label: '当前价格' },
  { key: 'quantity', label: '数量' },
  { key: 'defect', label: '瑕疵情况' },
  { key: 'remark', label: '备注' }
]

const shown = computed(() => props.selected.slice(0, grid.rows * grid.cols))
const gridStyle = computed(() => ({ margin: `${-grid.gap / 2}px` }))
const cellStyle = computed(() => ({ width: `${100 / grid.cols}%`, padding: `${grid.gap / 2}px` }))
const wmCount = 90
const wmStyle = computed(() => ({ color: watermark.color, opacity: watermark.opacity }))

const show = (k) => fields.value.includes(k)
const money = (v) => v == null ? '-' : Number(v).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
const remove = (p) => emit('update:selected', props.selected.filter(s => s.id !== p.id))

const EXPORT_WIDTH = 800

const render = async () => {
  const src = posterRef.value
  const wrap = document.createElement('div')
  wrap.style.cssText = `position:fixed;left:-99999px;top:0;width:${EXPORT_WIDTH}px;background:#fff;`
  const clone = src.cloneNode(true)
  clone.style.width = `${EXPORT_WIDTH}px`
  wrap.appendChild(clone)
  document.body.appendChild(wrap)
  try {
    return await html2canvas(clone, {
      scale: 2, useCORS: true, backgroundColor: '#ffffff', logging: false,
      width: EXPORT_WIDTH, height: clone.scrollHeight, windowWidth: 1200
    })
  } finally {
    wrap.remove()
  }
}

const download = async () => {
  generating.value = true
  try {
    const canvas = await render()
    const link = document.createElement('a')
    link.download = `物品展示_${Date.now()}.png`
    link.href = canvas.toDataURL('image/png')
    link.click()
    ElMessage.success('图片已生成并下载')
  } catch (e) {
    console.error(e)
    ElMessage.error('生成失败：' + (e.message || '未知错误'))
  } finally { generating.value = false }
}

const copyImage = async () => {
  if (!navigator.clipboard || !window.ClipboardItem) {
    return ElMessage.warning('当前浏览器不支持复制图片，请使用下载')
  }
  copying.value = true
  try {
    const canvas = await render()
    const blob = await new Promise((r) => canvas.toBlob(r, 'image/png'))
    await navigator.clipboard.write([new ClipboardItem({ 'image/png': blob })])
    ElMessage.success('图片已复制，可直接粘贴到微信')
  } catch (e) {
    ElMessage.error('复制失败，请使用下载')
  } finally { copying.value = false }
}
</script>

<style scoped>
.sec-title { margin: 0 0 12px; font-size: 15px; }
.row3 { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; }
.row3 .el-form-item { margin-bottom: 4px; }
.field-group { display: flex; flex-direction: column; gap: 4px; }
.field-group .el-checkbox { margin-right: 0; height: 30px; }
.wm-row { display: flex; gap: 12px; align-items: flex-end; margin-bottom: 8px; }
.wm-col { display: flex; flex-direction: column; gap: 4px; }
.wm-col.grow { flex: 1; }
.lbl { font-size: 12px; color: #8b93a5; }

.sel-list { display: flex; flex-direction: column; gap: 6px; max-height: 220px; overflow: auto; }
.sel-item {
  display: flex; align-items: center; gap: 8px; font-size: 13px;
  padding: 6px 8px; border-radius: 8px; background: #f7f9fc;
}
.sel-item img { width: 34px; height: 34px; border-radius: 6px; object-fit: cover; }
.sel-item .idx {
  width: 18px; height: 18px; border-radius: 50%; background: #3a6ff2; color: #fff;
  font-size: 11px; display: grid; place-items: center; flex-shrink: 0;
}
.sel-item .nm { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.sel-item .del { cursor: pointer; color: #b0b8c7; }
.sel-item .del:hover { color: #e0533f; }

/* ---------- 海报预览 ---------- */
.poster {
  position: relative; width: 100%; max-width: 880px;
  background: #fff; color: #1c2230;
  box-shadow: 0 14px 40px rgba(20,30,60,.22);
  border-radius: 18px; overflow: hidden; padding: 18px;
}
.poster-grid { display: flex; flex-wrap: wrap; }
.cell { box-sizing: border-box; display: flex; flex-direction: column; min-width: 0; }
.cell-img { position: relative; width: 100%; padding-top: 100%; background: #eef1f6; border-radius: 10px; overflow: hidden; }
.cell-img img { position: absolute; top: 0; left: 0; width: 100%; height: 100%; object-fit: cover; display: block; }
.cell-noimg { position: absolute; top: 0; left: 0; width: 100%; height: 100%; display: grid; place-items: center; color: #b8c0ce; font-size: 40px; }
.cell-index {
  position: absolute; top: 8px; left: 8px; min-width: 20px; height: 20px; padding: 0 6px;
  border-radius: 10px; background: rgba(31,42,68,.75); color: #fff; font-size: 12px;
  display: grid; place-items: center;
}
.cell-cap { padding: 8px 4px 2px; display: flex; flex-direction: column; gap: 3px; font-size: 12px; color: #5c667a; }
.cap-name { font-size: 14px; font-weight: 700; color: #1f2a44; line-height: 1.3; }
.cap-prices { display: flex; flex-wrap: wrap; gap: 6px; align-items: baseline; }
.cap-sell { font-size: 16px; font-weight: 700; color: #e0533f; }
.cap-sub { color: #8b93a5; }
.cap-line { line-height: 1.45; word-break: break-all; }
.cap-defect { color: #e0533f; }

/* ---------- 全图水印 ---------- */
.wm-layer { position: absolute; top: 0; left: 0; width: 100%; height: 100%; overflow: hidden; pointer-events: none; z-index: 6; }
.wm-grid {
  position: absolute; left: -50%; top: -50%; width: 200%; height: 200%;
  display: flex; flex-wrap: wrap; align-content: center; justify-content: center;
  transform: rotate(-30deg);
}
.wm-item { padding: 20px 40px; font-size: 22px; font-weight: 700; white-space: nowrap; letter-spacing: 2px; }
</style>
