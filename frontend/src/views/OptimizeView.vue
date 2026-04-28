<template>
  <AppShell>
    <div class="optimize-page">
      <el-card>
        <template #header>
          <h2>一键优化</h2>
        </template>
        <el-form :model="form" :rules="rules" ref="formRef" label-position="top" @submit.prevent="submit">
          <el-form-item label="原始提示词" prop="rawPrompt">
            <el-input v-model="form.rawPrompt" type="textarea" :rows="4" placeholder="输入你想要优化的提示词" />
          </el-form-item>
          <el-form-item label="补充背景（可选）" prop="contextNote">
            <el-input v-model="form.contextNote" type="textarea" :rows="2" placeholder="如：面向产品经理，要求结构清晰" />
          </el-form-item>
          <el-form-item label="目标模型" prop="targetProvider">
            <el-radio-group v-model="form.targetProvider">
              <el-radio-button value="CLAUDE">Claude</el-radio-button>
              <el-radio-button value="GPT">GPT</el-radio-button>
              <el-radio-button value="GEMINI">Gemini</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" native-type="submit" :loading="loading" size="large">
              开始优化
            </el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <el-card v-if="result" class="result-card">
        <template #header>
          <div class="result-header">
            <h3>优化结果</h3>
            <el-button size="small" @click="copyResult">复制</el-button>
          </div>
        </template>
        <pre class="result-text">{{ result }}</pre>
      </el-card>
    </div>
  </AppShell>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import AppShell from '../components/AppShell.vue'
import { optimize } from '../api'

const formRef = ref(null)
const loading = ref(false)
const result = ref('')

const form = reactive({
  rawPrompt: '',
  contextNote: '',
  targetProvider: 'CLAUDE',
})

const rules = {
  rawPrompt: [
    { required: true, message: '请输入提示词', trigger: 'blur' },
    { max: 12000, message: '不超过12000字', trigger: 'blur' },
  ],
  contextNote: [
    { max: 4000, message: '不超过4000字', trigger: 'blur' },
  ],
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  result.value = ''
  try {
    const { data } = await optimize(form.rawPrompt, form.contextNote, form.targetProvider)
    result.value = data.finalPrompt
    ElMessage.success('优化完成')
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '优化失败')
  } finally {
    loading.value = false
  }
}

function copyResult() {
  navigator.clipboard.writeText(result.value)
  ElMessage.success('已复制到剪贴板')
}
</script>

<style scoped>
.optimize-page {
  max-width: 800px;
  margin: 0 auto;
}
.result-card {
  margin-top: 20px;
}
.result-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.result-header h3 {
  margin: 0;
}
.result-text {
  white-space: pre-wrap;
  word-break: break-word;
  font-size: 14px;
  line-height: 1.6;
  margin: 0;
  background: #f5f7fa;
  padding: 16px;
  border-radius: 4px;
}
</style>
