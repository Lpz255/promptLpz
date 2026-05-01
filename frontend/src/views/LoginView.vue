<template>
  <div class="login-page">
    <div class="login-hero">
      <p class="eyebrow">提示词优化平台</p>
      <h1>登录后开始优化、查看历史与管理结果</h1>
      <p>一个面向提示词生产和迭代的前端工作台。</p>
    </div>

    <el-card class="login-card">
      <template #header>
        <div class="login-card__header">
          <h2>{{ isLogin ? '登录' : '注册' }}</h2>
          <el-switch
            v-model="isLogin"
            inline-prompt
            active-text="登录"
            inactive-text="注册"
          />
        </div>
      </template>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            show-password
          />
        </el-form-item>

        <el-button type="primary" native-type="submit" :loading="loading" class="submit-btn">
          {{ isLogin ? '登录' : '注册' }}
        </el-button>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { login, register } from '../api'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)
const isLogin = ref(true)

const form = reactive({ username: '', password: '' })

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 64, message: '用户名长度应为 3 到 64 个字符', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 8, max: 64, message: '密码长度应至少为 8 个字符', trigger: 'blur' },
    { pattern: /^(?=.*[A-Za-z])(?=.*\d)/, message: '密码需要同时包含字母和数字', trigger: 'blur' },
  ],
}

watch(isLogin, () => {
  formRef.value?.clearValidate()
})

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const apiFn = isLogin.value ? login : register
    const { data } = await apiFn(form.username, form.password)
    localStorage.setItem('token', data.token)
    localStorage.setItem('username', data.username)
    ElMessage.success(isLogin.value ? '登录成功' : '注册成功')
    router.push('/optimize')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '操作失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  gap: 24px;
  padding: 24px;
  background:
    radial-gradient(circle at top left, rgba(29, 78, 216, 0.2), transparent 32%),
    radial-gradient(circle at bottom right, rgba(15, 118, 110, 0.18), transparent 28%),
    #f3f4f6;
}

.login-hero {
  max-width: 560px;
  text-align: center;
}

.eyebrow {
  margin: 0 0 8px;
  letter-spacing: 0.08em;
  color: #2563eb;
}

.login-hero h1 {
  margin: 0;
  font-size: 34px;
}

.login-hero p {
  margin: 12px 0 0;
  color: #4b5563;
}

.login-card {
  width: min(420px, 100%);
  border-radius: 20px;
}

.login-card__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.login-card__header h2 {
  margin: 0;
}

.submit-btn {
  width: 100%;
}
</style>
