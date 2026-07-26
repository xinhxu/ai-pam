<template>
  <div>
    <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px">
      <h2 style="margin: 0">我的持仓</h2>
      <el-button type="primary" @click="openDialog()">+ 新增持仓</el-button>
    </div>

    <el-table :data="holdings" stripe v-loading="loading" empty-text="暂无持仓，点击右上角添加">
      <el-table-column prop="symbol" label="代码" width="120" />
      <el-table-column prop="name" label="名称" width="160" />
      <el-table-column prop="market" label="市场" width="80" />
      <el-table-column prop="quantity" label="数量" width="120" />
      <el-table-column prop="costPrice" label="成本价" width="120" />
      <el-table-column prop="buyDate" label="买入日期" width="130" />
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="primary" @click="openDialog(row)">编辑</el-button>
          <el-popconfirm title="确定删除这条持仓？" @confirm="handleDelete(row.id)">
            <template #reference>
              <el-button size="small" type="danger">删除</el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <!-- 新增/编辑对话框 -->
    <el-dialog
      :title="isEdit ? '编辑持仓' : '新增持仓'"
      v-model="dialogVisible"
      width="500px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="代码" prop="symbol">
          <el-input v-model="form.symbol" placeholder="如 0700, AAPL" />
        </el-form-item>
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="如 腾讯控股" />
        </el-form-item>
        <el-form-item label="市场" prop="market">
          <el-radio-group v-model="form.market">
            <el-radio value="HK">港股</el-radio>
            <el-radio value="US">美股</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="数量" prop="quantity">
          <el-input-number v-model="form.quantity" :min="0" :precision="4" style="width: 100%" />
        </el-form-item>
        <el-form-item label="成本价" prop="costPrice">
          <el-input-number v-model="form.costPrice" :min="0" :precision="4" style="width: 100%" />
        </el-form-item>
        <el-form-item label="买入日期" prop="buyDate">
          <el-date-picker v-model="form.buyDate" type="date" format="YYYY-MM-DD" value-format="YYYY-MM-DD"
            style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave" :loading="saving">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { holdingApi } from '@/api/holding'

const holdings = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const isEdit = ref(false)
const editId = ref(null)
const formRef = ref(null)

const form = reactive({
  symbol: '',
  name: '',
  market: 'HK',
  quantity: null,
  costPrice: null,
  buyDate: ''
})

const rules = {
  symbol: [{ required: true, message: '请输入股票代码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入股票名称', trigger: 'blur' }],
  market: [{ required: true, message: '请选择市场', trigger: 'change' }],
  quantity: [{ required: true, message: '请输入数量', trigger: 'blur' }],
  costPrice: [{ required: true, message: '请输入成本价', trigger: 'blur' }],
  buyDate: [{ required: true, message: '请选择买入日期', trigger: 'change' }]
}

function resetForm() {
  form.symbol = ''
  form.name = ''
  form.market = 'HK'
  form.quantity = null
  form.costPrice = null
  form.buyDate = ''
  isEdit.value = false
  editId.value = null
}

function openDialog(row) {
  resetForm()
  if (row) {
    isEdit.value = true
    editId.value = row.id
    Object.assign(form, {
      symbol: row.symbol,
      name: row.name,
      market: row.market,
      quantity: row.quantity,
      costPrice: row.costPrice,
      buyDate: row.buyDate
    })
  }
  dialogVisible.value = true
}

async function loadHoldings() {
  loading.value = true
  try {
    holdings.value = await holdingApi.list()
  } catch (e) {
    ElMessage.error('加载持仓失败: ' + e.message)
  } finally {
    loading.value = false
  }
}

async function handleSave() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    if (isEdit.value) {
      await holdingApi.update(editId.value, { ...form })
      ElMessage.success('更新成功')
    } else {
      await holdingApi.create({ ...form })
      ElMessage.success('添加成功，正在回补历史数据...')
    }
    dialogVisible.value = false
    await loadHoldings()
  } catch (e) {
    ElMessage.error('保存失败: ' + e.message)
  } finally {
    saving.value = false
  }
}

async function handleDelete(id) {
  try {
    await holdingApi.delete(id)
    ElMessage.success('已删除')
    await loadHoldings()
  } catch (e) {
    ElMessage.error('删除失败: ' + e.message)
  }
}

onMounted(() => {
  loadHoldings()
})
</script>
