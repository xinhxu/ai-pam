<template>
  <div>
    <h2 style="margin: 0 0 16px">历史报告</h2>

    <el-table :data="reports" stripe v-loading="loading" empty-text="暂无历史报告">
      <el-table-column label="报告周期" width="260">
        <template #default="{ row }">
          {{ row.weekStart }} ~ {{ row.weekEnd }}
        </template>
      </el-table-column>
      <el-table-column label="触发方式" width="100">
        <template #default="{ row }">
          <el-tag :type="row.triggerType === 'AUTO' ? 'success' : 'primary'" size="small">
            {{ row.triggerType === 'AUTO' ? '自动' : '手动' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="生成时间" width="180" />
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button size="small" type="primary" @click="showDetail(row)">查看</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 查看详情对话框 -->
    <el-dialog v-model="detailVisible" title="报告详情" width="800px" top="5vh">
      <div class="report-content" v-html="renderedDetail"></div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { reviewApi } from '@/api/review'

const reports = ref([])
const loading = ref(false)
const detailVisible = ref(false)
const detailReport = ref(null)

const renderedDetail = computed(() => {
  if (!detailReport.value?.aiReport) return ''
  return detailReport.value.aiReport
    .replace(/\n/g, '<br>')
    .replace(/### (.+)/g, '<h3>$1</h3>')
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
})

async function loadReports() {
  loading.value = true
  try {
    reports.value = await reviewApi.list()
  } finally {
    loading.value = false
  }
}

function showDetail(row) {
  detailReport.value = row
  detailVisible.value = true
}

onMounted(() => {
  loadReports()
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
