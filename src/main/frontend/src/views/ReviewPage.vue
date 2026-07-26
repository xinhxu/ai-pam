<template>
  <div>
    <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px">
      <h2 style="margin: 0">本周复盘报告</h2>
      <el-button type="primary" @click="handleGenerate" :loading="generating">
        <el-icon style="margin-right: 4px"><Refresh /></el-icon>
        生成复盘报告
      </el-button>
    </div>

    <el-alert
      v-if="report && report.missingDates && report.missingDates !== '[]'"
      title="数据完整性提示"
      type="warning"
      :description="'本周缺失数据：' + JSON.parse(report.missingDates).join(', ')"
      show-icon
      style="margin-bottom: 16px"
      closable
    />

    <el-card v-if="report" style="margin-top: 16px">
      <template #header>
        <div style="display: flex; justify-content: space-between">
          <span>{{ report.weekStart }} ~ {{ report.weekEnd }} 复盘报告</span>
          <el-tag :type="report.triggerType === 'AUTO' ? 'success' : 'primary'" size="small">
            {{ report.triggerType === 'AUTO' ? '自动生成' : '手动生成' }}
          </el-tag>
        </div>
      </template>
      <div class="report-content" v-html="renderedReport"></div>
    </el-card>

    <el-empty v-else description="暂无复盘报告，请点击「生成复盘报告」按钮" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import { reviewApi } from '@/api/review'

const report = ref(null)
const generating = ref(false)

const renderedReport = computed(() => {
  if (!report.value?.aiReport) return ''
  return report.value.aiReport
    .replace(/\n/g, '<br>')
    .replace(/### (.+)/g, '<h3>$1</h3>')
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
})

async function loadLatest() {
  try {
    report.value = await reviewApi.getLatest()
  } catch (e) {
    report.value = null
  }
}

async function handleGenerate() {
  generating.value = true
  try {
    report.value = await reviewApi.generate()
    ElMessage.success('复盘报告生成成功')
  } catch (e) {
    ElMessage.error('生成失败: ' + e.message)
  } finally {
    generating.value = false
  }
}

onMounted(() => {
  loadLatest()
})
</script>

<style scoped>
.report-content {
  line-height: 1.8;
  font-size: 14px;
}
.report-content h3 {
  margin: 16px 0 8px;
  color: #303133;
}
</style>
