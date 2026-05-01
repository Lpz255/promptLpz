<template>
  <AppShell>
    <div class="page optimize-page">
      <section class="hero-card">
        <div class="hero-copy">
          <p class="eyebrow">提示词优化工作台</p>
          <h2>把原始需求整理成更可执行、更稳定的提示词</h2>
          <p class="hero-text">
            支持按编码或设计场景优化，并可切换目标模型。
          </p>
        </div>
        <div class="hero-stats">
          <el-tag type="info">目标模型：{{ providerLabel(form.targetProvider) }}</el-tag>
          <el-tag :type="modeTagType(form.optimizationMode)">{{ modeLabel(form.optimizationMode) }}</el-tag>
        </div>
      </section>

      <el-card class="panel-card">
        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          @submit.prevent
        >
          <el-form-item label="原始提示词" prop="rawPrompt">
            <el-input
              v-model="form.rawPrompt"
              type="textarea"
              :rows="8"
              maxlength="12000"
              show-word-limit
              placeholder="输入你想优化的原始提示词"
            />
          </el-form-item>

          <el-form-item label="补充背景（可选）" prop="contextNote">
            <el-input
              v-model="form.contextNote"
              type="textarea"
              :rows="4"
              maxlength="4000"
              show-word-limit
              placeholder="补充业务背景、受众、限制条件或期望风格"
            />
          </el-form-item>

          <div class="form-grid">
            <el-form-item label="目标模型" prop="targetProvider">
              <el-radio-group v-model="form.targetProvider">
                <el-radio-button value="CLAUDE">Claude</el-radio-button>
                <el-radio-button value="GPT">GPT</el-radio-button>
                <el-radio-button value="GEMINI">Gemini</el-radio-button>
              </el-radio-group>
            </el-form-item>

            <el-form-item label="优化模式" prop="optimizationMode">
              <el-radio-group v-model="form.optimizationMode">
                <el-radio-button value="CODING">编码</el-radio-button>
                <el-radio-button value="DESIGN">设计</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </div>

          <div class="action-row">
            <el-button type="primary" size="large" :loading="loading" @click="submit">
              开始优化
            </el-button>
            <el-button size="large" :disabled="!result" @click="copyResult">
              复制结果
            </el-button>
          </div>
        </el-form>
      </el-card>

      <el-card v-if="result" class="panel-card result-card">
        <template #header>
          <div class="card-header">
            <div>
              <h3>优化结果</h3>
              <p>请求编号：{{ result.requestId ?? '-' }}，状态：{{ result.status || '-' }}</p>
            </div>
            <el-tag :type="modeTagType(result.optimizationMode)">{{ modeLabel(result.optimizationMode) }}</el-tag>
          </div>
        </template>

        <div class="result-meta">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="目标模型">{{ providerLabel(result.targetProvider) }}</el-descriptions-item>
            <el-descriptions-item label="优化模式">{{ modeLabel(result.optimizationMode) }}</el-descriptions-item>
            <el-descriptions-item label="状态">{{ result.status }}</el-descriptions-item>
            <el-descriptions-item label="请求编号">{{ result.requestId }}</el-descriptions-item>
          </el-descriptions>
        </div>

        <div class="result-block">
          <h4>优化后提示词</h4>
          <pre class="result-text">{{ result.finalPrompt }}</pre>
        </div>
      </el-card>
    </div>
  </AppShell>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import AppShell from '../components/AppShell.vue'
import { optimize } from '../api'

const formRef = ref(null)
const loading = ref(false)
const result = ref(null)

const form = reactive({
  rawPrompt: '',
  contextNote: '',
  targetProvider: 'GPT',
  optimizationMode: 'CODING',
})

const rules = {
  rawPrompt: [
    { required: true, message: '请输入原始提示词', trigger: 'blur' },
    { max: 12000, message: '原始提示词不能超过 12000 个字符', trigger: 'blur' },
  ],
  contextNote: [
    { max: 4000, message: '补充背景不能超过 4000 个字符', trigger: 'blur' },
  ],
}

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

function modeTagType(value) {
  return value === 'DESIGN' ? 'success' : 'primary'
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  result.value = null

  try {
    const { data } = await optimize(
      form.rawPrompt,
      form.contextNote,
      form.targetProvider,
      form.optimizationMode
    )
    result.value = data
    ElMessage.success('优化完成')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '优化失败')
  } finally {
    loading.value = false
  }
}

async function copyResult() {
  if (!result.value?.finalPrompt) return
  await navigator.clipboard.writeText(result.value.finalPrompt)
  ElMessage.success('已复制结果')
}
</script>

<style scoped>
.optimize-page {
  display: grid;
  gap: 20px;
}

.hero-card {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 24px;
  border-radius: 20px;
  background: linear-gradient(135deg, #1d4ed8 0%, #0f766e 100%);
  color: #fff;
}

.eyebrow {
  margin: 0 0 8px;
  opacity: 0.8;
  letter-spacing: 0.08em;
}

.hero-copy h2 {
  margin: 0;
  font-size: 28px;
}

.hero-text {
  margin: 10px 0 0;
  max-width: 560px;
  opacity: 0.92;
}

.hero-stats {
  display: flex;
  flex-direction: column;
  gap: 10px;
  align-items: flex-end;
  justify-content: center;
}

.panel-card,
.result-card {
  border-radius: 20px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
}

.action-row {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}

.card-header h3 {
  margin: 0;
}

.card-header p {
  margin: 6px 0 0;
  color: #6b7280;
  font-size: 13px;
}

.result-block {
  margin-top: 20px;
}

.result-block h4 {
  margin: 0 0 12px;
}

.result-text {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.75;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 14px;
  padding: 16px;
}

@media (max-width: 768px) {
  .hero-card,
  .card-header {
    flex-direction: column;
  }

  .hero-stats {
    align-items: flex-start;
  }

  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
