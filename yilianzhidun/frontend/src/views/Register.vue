<template>
  <div class="register-container">
    <div class="bg-pattern"></div>

    <div class="register-wrapper">
      <!-- 左侧品牌区 -->
      <div class="brand-panel">
        <div class="brand-logo">
          <svg viewBox="0 0 120 120" fill="none" xmlns="http://www.w3.org/2000/svg">
            <circle cx="60" cy="60" r="55" stroke="white" stroke-width="2" fill="none" opacity="0.3"/>
            <circle cx="60" cy="60" r="45" stroke="white" stroke-width="1.5" fill="none" opacity="0.5"/>
            <path d="M60 25L60 95M25 60L95 60" stroke="white" stroke-width="6" stroke-linecap="round"/>
            <circle cx="60" cy="60" r="15" fill="white"/>
          </svg>
        </div>
        <h1 class="brand-title">用户注册</h1>
        <p class="brand-desc">加入医疗隐私转诊平台，享受安全的医疗数据服务</p>
        <div class="brand-features">
          <div class="feature-item">
            <el-icon size="20"><Lock /></el-icon>
            <div>
              <div class="feature-title">国密算法加密</div>
              <div class="feature-desc">SM2/SM3/SM4 全方位保护</div>
            </div>
          </div>
          <div class="feature-item">
            <el-icon size="20"><Link /></el-icon>
            <div>
              <div class="feature-title">区块链存证</div>
              <div class="feature-desc">所有操作可追溯可审计</div>
            </div>
          </div>
          <div class="feature-item">
            <el-icon size="20"><User /></el-icon>
            <div>
              <div class="feature-title">双因子认证</div>
              <div class="feature-desc">人脸+私钥双重验证</div>
            </div>
          </div>
        </div>
      </div>

      <!-- 右侧注册区 -->
      <div class="register-panel">
        <div class="register-header">
          <h3>创建账户</h3>
          <p>填写信息完成注册</p>
        </div>

        <el-form :model="form" :rules="rules" ref="formRef" class="register-form">
          <el-row :gutter="16">
            <el-col :span="12">
              <div class="form-group">
                <label class="form-label">用户名</label>
                <el-form-item prop="username">
                  <el-input v-model="form.username" placeholder="请设置用户名" size="large" clearable>
                    <template #prefix><el-icon color="#0d8a7c"><User /></el-icon></template>
                  </el-input>
                </el-form-item>
              </div>
            </el-col>
            <el-col :span="12">
              <div class="form-group">
                <label class="form-label">真实姓名</label>
                <el-form-item prop="realName">
                  <el-input v-model="form.realName" placeholder="请输入真实姓名" size="large" clearable>
                    <template #prefix><el-icon color="#0d8a7c"><UserFilled /></el-icon></template>
                  </el-input>
                </el-form-item>
              </div>
            </el-col>
          </el-row>

          <div class="form-group">
            <label class="form-label">密码</label>
            <el-form-item prop="password">
              <el-input v-model="form.password" type="password" placeholder="请设置密码 (至少6位)" size="large" show-password>
                <template #prefix><el-icon color="#0d8a7c"><Lock /></el-icon></template>
              </el-input>
            </el-form-item>
          </div>

          <div class="form-group">
            <label class="form-label">确认密码</label>
            <el-form-item prop="confirmPassword">
              <el-input v-model="form.confirmPassword" type="password" placeholder="请再次输入密码" size="large" show-password>
                <template #prefix><el-icon color="#0d8a7c"><Lock /></el-icon></template>
              </el-input>
            </el-form-item>
          </div>

          <div class="form-group">
            <label class="form-label">手机号 (选填)</label>
            <el-form-item prop="phone">
              <el-input v-model="form.phone" placeholder="请输入手机号" size="large" clearable>
                <template #prefix><el-icon color="#0d8a7c"><Phone /></el-icon></template>
              </el-input>
            </el-form-item>
          </div>

          <div class="form-group">
            <label class="form-label">注册角色</label>
            <el-form-item prop="role">
              <el-radio-group v-model="form.role" size="large">
                <el-radio-button value="PATIENT">患者</el-radio-button>
                <el-radio-button value="DOCTOR">医生</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </div>

          <el-button type="primary" size="large" class="register-btn" :loading="loading" @click="handleRegister">
            注册账户
          </el-button>
        </el-form>

        <div class="register-footer">
          <span>已有账号？</span>
          <el-button type="text" class="login-link" @click="$router.push('/login')">立即登录</el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import api from '../api'
import { ElMessage } from 'element-plus'
import { Lock, Link, User, UserFilled, Phone } from '@element-plus/icons-vue'

const router = useRouter()
const loading = ref(false)
const formRef = ref(null)
const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  realName: '',
  phone: '',
  role: 'PATIENT'
})

const validatePass2 = (rule, value, callback) => {
  if (value === '') {
    callback(new Error('请再次输入密码'))
  } else if (value !== form.password) {
    callback(new Error('两次输入密码不一致'))
  } else {
    callback()
  }
}

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少6位', trigger: 'blur' }
  ],
  confirmPassword: [{ validator: validatePass2, trigger: 'blur' }],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }]
}

const handleRegister = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const registerData = { ...form }
    delete registerData.confirmPassword
    await api.register(registerData)
    ElMessage.success('注册成功，正在跳转登录...')
    setTimeout(() => {
      router.push('/login')
    }, 1000)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.register-container {
  min-height: 100vh;
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  background:
    radial-gradient(1100px 520px at 12% -8%, rgba(28, 158, 142, 0.22), transparent 60%),
    radial-gradient(900px 560px at 108% 112%, rgba(14, 116, 144, 0.18), transparent 55%),
    linear-gradient(160deg, #0a2232 0%, #081c2a 55%, #0a2633 100%);
  font-family: var(--med-font-sans);
}

.bg-pattern {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  pointer-events: none;
  background-image:
    radial-gradient(circle at 14% 14%, rgba(43, 174, 156, 0.22) 0%, transparent 46%),
    radial-gradient(circle at 86% 10%, rgba(20, 132, 163, 0.2) 0%, transparent 46%),
    radial-gradient(circle at 88% 84%, rgba(43, 174, 156, 0.14) 0%, transparent 46%),
    radial-gradient(circle at 10% 86%, rgba(67, 198, 176, 0.12) 0%, transparent 46%);
}

.register-wrapper {
  position: relative;
  z-index: 10;
  display: flex;
  width: 960px;
  background: #f6fafb;
  border: 1px solid rgba(224, 250, 244, 0.14);
  border-radius: 26px;
  box-shadow: 0 40px 90px -24px rgba(2, 14, 20, 0.6);
  overflow: hidden;
}

/* 左侧品牌 */
.brand-panel {
  width: 360px;
  background: linear-gradient(148deg, rgba(13, 44, 60, 0.96) 0%, rgba(9, 34, 47, 0.99) 58%, rgba(11, 54, 56, 0.97) 100%);
  padding: 48px 36px;
  display: flex;
  flex-direction: column;
  color: #edfbf8;
}

.brand-logo {
  width: 80px;
  height: 80px;
  margin-bottom: 20px;
}

.brand-title {
  font-size: 26px;
  font-weight: 800;
  margin: 0 0 8px;
  letter-spacing: -0.02em;
}

.brand-desc {
  font-size: 14px;
  opacity: 0.82;
  margin: 0 0 36px;
  line-height: 1.7;
}

.brand-features {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.feature-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.feature-item .el-icon {
  margin-top: 2px;
  color: #43c6b0;
}

.feature-title {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 2px;
}

.feature-desc {
  font-size: 13px;
  opacity: 0.75;
}

/* 右侧注册 */
.register-panel {
  flex: 1;
  padding: 44px 48px;
  display: flex;
  flex-direction: column;
}

.register-header h3 {
  font-size: 26px;
  font-weight: 800;
  color: var(--med-ink);
  margin: 0 0 4px;
  letter-spacing: -0.025em;
}

.register-header p {
  font-size: 14px;
  color: var(--med-ink-muted);
  margin: 0 0 28px;
}

.register-form {
  flex: 1;
}

.form-group {
  margin-bottom: 16px;
}

.form-label {
  display: block;
  font-size: 14px;
  font-weight: 600;
  color: var(--med-ink);
  margin-bottom: 8px;
}

.register-form :deep(.el-form-item) {
  margin-bottom: 0;
}

.register-form :deep(.el-input__wrapper) {
  border-radius: 12px;
  background: #fbfdfe;
  box-shadow: 0 0 0 1px rgba(13, 31, 43, 0.12) inset;
  transition: box-shadow var(--med-motion-base) var(--med-ease-out), background var(--med-motion-base) var(--med-ease-out);
  padding: 8px 12px;
}

.register-form :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px rgba(13, 138, 124, 0.42) inset;
}

.register-form :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 2px #0d8a7c inset, 0 0 0 5px rgba(13, 138, 124, 0.1);
}

.register-form :deep(.el-input__inner) {
  color: var(--med-ink);
}

.register-btn {
  width: 100%;
  height: 52px;
  border-radius: 12px;
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.05em;
  background: linear-gradient(180deg, #0e9485 0%, #0a7d71 100%);
  border: none;
  margin-top: 8px;
  box-shadow: 0 12px 26px -8px rgba(13, 138, 124, 0.5);
  transition: transform var(--med-motion-base) var(--med-ease-out), box-shadow var(--med-motion-base) var(--med-ease-out);
}

.register-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 16px 30px -8px rgba(13, 138, 124, 0.6);
}

.register-footer {
  text-align: center;
  padding-top: 20px;
  margin-top: auto;
  color: var(--med-ink-muted);
  font-size: 14px;
}

.login-link {
  color: var(--med-accent);
  font-weight: 600;
}
</style>
