<template>
  <AppShell>
    <div class="history-page">
      <el-card>
        <template #header>
          <h2>历史记录</h2>
        </template>
        <el-table :data="records" v-loading="loading" stripe>
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="targetProvider" label="目标模型" width="120" />
          <el-table-column label="优化结果" min-width="300">
            <template #default="{ row }">
              {{ row.finalPrompt.substring(0, 80) }}{{ row.finalPrompt.length > 80 ? '...' : '' }}
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="时间" width="180" />
          <el-table-column label="操作" width="100">
            <template #default="{ row }">
              <el-button link type="primary" @click="viewDetail(row)">查看</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>

      <el-dialog v-model="detailVisible" title="优化详情" width="700px">
        <p><strong>目标模型：</strong>{{ detailRecord?.targetProvider }}</p>
        <p><strong>时间：</strong>{{ detailRecord?.createdAt }}</p>
        <div style="margin-top:12px">
          <el-button size="small" @click="copyDetail">复制</el-button>
        </div>
        <pre class="detail-text">{{ detailRecord?.finalPrompt }}</pre>
      </el-dialog>
    </div>
  </AppShell>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import AppShell from '../components/AppShell.vue'
import { listHistory, getHistoryDetail } from '../api'

const loading = ref(false)
const records = ref([])
const detailVisible = ref(false)
const detailRecord = ref(null)

onMounted(async () => {
  loading.value = true
  try {
    const { data } = await listHistory()
    records.value = data
  } catch (e) {
    ElMessage.error('加载历史失败')
  } finally {
    loading.value = false
  }
})

async function viewDetail(row) {
  try {
    const { data } = await getHistoryDetail(row.id)
    detailRecord.value = data
    detailVisible.value = true
  } catch (e) {
    ElMessage.error('加载详情失败')
  }
}

function copyDetail() {
  navigator.clipboard.writeText(detailRecord.value?.finalPrompt || '')
  ElMessage.success('已复制到剪贴板')
}
</script>

<style scoped>
.history-page {
  max-width: 900px;
  margin: 0 auto;
}
.detail-text {
  white-space: pre-wrap;
  word-break: break-word;
  font-size: 14px;
  line-height: 1.6;
  margin-top: 12px;
  background: #f5f7fa;
  padding: 16px;
  border-radius: 4px;
}
</style>
