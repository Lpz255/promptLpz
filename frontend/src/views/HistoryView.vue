<template>
  <AppShell>
    <div class="page history-page">
      <el-card class="panel-card">
        <template #header>
          <div class="card-header">
            <div>
              <h2>历史记录</h2>
              <p>查看最近的优化请求与结果。</p>
            </div>
            <el-button :loading="loading" @click="loadHistory">刷新</el-button>
          </div>
        </template>

        <el-empty v-if="!loading && records.length === 0" description="暂无历史记录" />

        <el-table v-else :data="records" v-loading="loading" stripe>
          <el-table-column prop="id" label="编号" width="90" />
          <el-table-column label="目标模型" width="120">
            <template #default="{ row }">
              {{ providerLabel(row.targetProvider) }}
            </template>
          </el-table-column>
          <el-table-column label="优化模式" width="120">
            <template #default="{ row }">
              {{ modeLabel(row.optimizationMode) }}
            </template>
          </el-table-column>
          <el-table-column label="原始提示词" min-width="220">
            <template #default="{ row }">
              {{ truncate(row.rawPrompt, 60) }}
            </template>
          </el-table-column>
          <el-table-column label="优化结果" min-width="240">
            <template #default="{ row }">
              {{ truncate(row.finalPrompt, 80) }}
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

      <el-dialog v-model="detailVisible" title="历史详情" width="760px">
        <template v-if="detailRecord">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="编号">{{ detailRecord.id }}</el-descriptions-item>
            <el-descriptions-item label="用户编号">{{ detailRecord.userId }}</el-descriptions-item>
            <el-descriptions-item label="目标模型">{{ providerLabel(detailRecord.targetProvider) }}</el-descriptions-item>
            <el-descriptions-item label="优化模式">{{ modeLabel(detailRecord.optimizationMode) }}</el-descriptions-item>
            <el-descriptions-item label="时间">{{ detailRecord.createdAt }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-block">
            <h4>原始提示词</h4>
            <pre class="detail-text">{{ detailRecord.rawPrompt }}</pre>
          </div>

          <div class="detail-block">
            <h4>优化结果</h4>
            <pre class="detail-text">{{ detailRecord.finalPrompt }}</pre>
          </div>

          <div class="detail-actions">
            <el-button size="small" @click="copyDetail">复制结果</el-button>
          </div>
        </template>
      </el-dialog>
    </div>
  </AppShell>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import AppShell from '../components/AppShell.vue'
import { getHistoryDetail, listHistory } from '../api'

const loading = ref(false)
const records = ref([])
const detailVisible = ref(false)
const detailRecord = ref(null)

const providerMap = {
  CLAUDE: 'Claude',
  GPT: 'GPT',
  GEMINI: 'Gemini',
}

const modeMap = {
  CODING: '编码',
  DESIGN: '设计',
}

function providerLabel(value) {
  return providerMap[value] || value || '-'
}

function modeLabel(value) {
  return modeMap[value] || value || '-'
}

function truncate(value, maxLength) {
  if (!value) return '-'
  return value.length > maxLength ? `${value.slice(0, maxLength)}...` : value
}

async function loadHistory() {
  loading.value = true
  try {
    const { data } = await listHistory()
    records.value = data
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载历史失败')
  } finally {
    loading.value = false
  }
}

async function viewDetail(row) {
  try {
    const { data } = await getHistoryDetail(row.id)
    detailRecord.value = data
    detailVisible.value = true
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载详情失败')
  }
}

async function copyDetail() {
  if (!detailRecord.value?.finalPrompt) return
  await navigator.clipboard.writeText(detailRecord.value.finalPrompt)
  ElMessage.success('已复制结果')
}

onMounted(loadHistory)
</script>

<style scoped>
.history-page {
  display: grid;
  gap: 20px;
}

.panel-card {
  border-radius: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}

.card-header h2 {
  margin: 0;
}

.card-header p {
  margin: 6px 0 0;
  color: #6b7280;
}

.detail-block {
  margin-top: 20px;
}

.detail-block h4 {
  margin: 0 0 12px;
}

.detail-text {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.75;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 14px;
  padding: 16px;
}

.detail-actions {
  margin-top: 16px;
}

@media (max-width: 768px) {
  .card-header {
    flex-direction: column;
  }
}
</style>
