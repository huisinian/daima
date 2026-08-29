<template>
  <main class="login-page">
    <div class="vital-grid" aria-hidden="true"></div>
    <div class="page-glow" aria-hidden="true"></div>
    <div class="ecg-wave" aria-hidden="true">
      <svg viewBox="0 0 720 90" preserveAspectRatio="none">
        <path d="M0 45 H78 l10 -22 12 34 14 -38 14 42 12 -52 10 30 12 -10 40 0 8 -18 12 30 14 -40 12 44 10 -58 10 28 12 -8 38 0 10 -20 12 32 14 -42 12 42 12 -54 10 26 12 -10 48 0" fill="none" stroke-linecap="round" stroke-linejoin="round" />
      </svg>
    </div>

    <section class="login-shell">
      <aside class="brand-panel">
        <div class="brand-orbit" aria-hidden="true"></div>

        <div class="brand-lockup">
          <div class="brand-mark" aria-hidden="true">
            <svg viewBox="0 0 48 48" fill="none">
              <path d="M24 10v28M10 24h28" stroke="currentColor" stroke-width="5.4" stroke-linecap="round" />
              <circle cx="24" cy="24" r="6.4" fill="currentColor" />
            </svg>
          </div>
          <div><strong>医链智盾</strong><small>可信急救协同网络</small></div>
        </div>

        <div class="brand-copy">
          <p class="system-state"><span></span>急救协同系统在线</p>
          <h1>可信急救转诊智能体</h1>
          <p>AI 分析病情，推荐接诊医院，完成可信交接与全程追踪。</p>
        </div>

        <div class="care-flow" aria-label="急救转诊闭环">
          <div><i>01</i><span><b>急救患者</b><small>采集主诉与生命体征</small></span></div>
          <div><i>02</i><span><b>AI 病情分析</b><small>识别风险与急救信号</small></span></div>
          <div><i>03</i><span><b>智能推荐医院</b><small>多目标匹配接诊能力</small></span></div>
          <div><i>04</i><span><b>可信病历交接</b><small>转诊追踪与完整审计</small></span></div>
        </div>

        <div class="hospital-network" aria-hidden="true">
          <span class="network-line line-one"></span><span class="network-line line-two"></span>
          <i class="node node-one"></i><i class="node node-two"></i><i class="node node-three"></i>
        </div>

        <div class="trust-row">
          <span><el-icon><Lock /></el-icon>国密保护</span>
          <span><el-icon><Connection /></el-icon>联盟链存证</span>
          <span><el-icon><View /></el-icon>全程审计</span>
        </div>
      </aside>

      <section class="login-panel">
        <div class="login-heading">
          <span class="mobile-brand">医链智盾</span>
          <h2>欢迎登录</h2>
          <p>使用已授权账号进入可信急救转诊工作台</p>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" class="login-form" label-position="top">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="请输入用户名" size="large" clearable autocomplete="username">
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" type="password" placeholder="请输入密码" size="large" show-password autocomplete="current-password" @keyup.enter="handleLogin">
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-button type="primary" size="large" class="login-button" :loading="loading" @click="handleLogin">登录系统</el-button>
        </el-form>

        <section class="demo-accounts" aria-labelledby="demo-title">
          <div class="demo-heading"><b id="demo-title">快捷演示登录</b><span>点击身份自动登录</span></div>
          <div class="account-grid">
            <button v-for="account in accounts" :key="account.username" type="button" class="account" @click="quickLogin(account.username)">
              <span :class="['role-icon', account.tone]">{{ account.short }}</span>
              <span><b>{{ account.role }}</b><small>{{ account.username }}</small></span>
              <el-icon class="account-arrow"><ArrowRight /></el-icon>
            </button>
          </div>
        </section>

        <div class="login-footer">
          <el-button text class="register-link" @click="$router.push('/register')">没有账号？申请注册</el-button>
          <p><el-icon><CircleCheck /></el-icon>仅限授权人员访问，关键操作将记录审计日志</p>
        </div>
      </section>
    </section>
  </main>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../store/user'
import api from '../api'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const formRef = ref(null)
const form = reactive({ username: '', password: '' })
const accounts = [
  { role: '患者', short: '患', username: 'patient1', tone: 'patient' },
  { role: '医生', short: '医', username: 'doctor1', tone: 'doctor' },
  { role: '护士', short: '护', username: 'nurse1', tone: 'nurse' },
  { role: '监管', short: '监', username: 'supervisor1', tone: 'supervisor' }
]
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

onMounted(() => {
  localStorage.removeItem('user')
  localStorage.removeItem('token')
  localStorage.removeItem('pinia')
})

async function handleLogin() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid || loading.value) return
  loading.value = true
  try {
    const response = await api.login(form)
    if (response.code === 200 && response.data) {
      userStore.setUser(response.data)
      ElMessage.success(`欢迎，${response.data.realName}`)
      router.push('/dashboard')
    } else {
      ElMessage.error(response.message || '用户名或密码不正确')
    }
  } catch {
    ElMessage.error('登录失败，请检查网络连接后重试')
  } finally {
    loading.value = false
  }
}

function quickLogin(username) {
  form.username = username
  form.password = '123456'
  handleLogin()
}
</script>

<style scoped>
/* design-taste-frontend | redesign | variance=5 motion=5 density=4 | precision clinical */
.login-page {
  --deep: #0a2130;
  --deep-2: #0d2c3c;
  --teal: #0d8a7c;
  --teal-2: #43c6b0;
  --porcelain: #f6fafb;
  --ink: #0d1f2b;
  --muted: #5c7180;
  --line: rgba(13, 31, 43, 0.12);
  min-height: 100dvh;
  position: relative;
  display: grid;
  place-items: center;
  overflow: auto;
  padding: 40px;
  background:
    radial-gradient(1100px 520px at 12% -8%, rgba(28, 158, 142, 0.22), transparent 60%),
    radial-gradient(900px 560px at 108% 112%, rgba(14, 116, 144, 0.18), transparent 55%),
    linear-gradient(160deg, #0a2232 0%, #081c2a 55%, #0a2633 100%);
  font-family: var(--med-font-sans);
}

.vital-grid {
  position: fixed;
  inset: 0;
  pointer-events: none;
  opacity: 0.14;
  background-image:
    linear-gradient(rgba(124, 214, 197, 0.16) 1px, transparent 1px),
    linear-gradient(90deg, rgba(124, 214, 197, 0.16) 1px, transparent 1px);
  background-size: 48px 48px;
  mask-image: linear-gradient(90deg, #000 0%, rgba(0, 0, 0, 0.85) 55%, transparent 92%);
}

.page-glow {
  position: fixed;
  inset: 0;
  pointer-events: none;
  background: radial-gradient(700px 380px at 78% 18%, rgba(67, 198, 176, 0.1), transparent 65%);
}

.ecg-wave {
  position: fixed;
  left: -6%;
  right: 36%;
  top: 22%;
  height: 120px;
  opacity: 0.3;
  overflow: hidden;
  pointer-events: none;
}

.ecg-wave svg {
  width: 100%;
  height: 100%;
  overflow: visible;
}

.ecg-wave path {
  stroke: var(--teal-2);
  stroke-width: 2;
  filter: drop-shadow(0 0 8px rgba(67, 198, 176, 0.55));
  stroke-dasharray: 1400;
  stroke-dashoffset: 1400;
  animation: ecg-trace 7s var(--med-ease-out) infinite;
}

.login-shell {
  position: relative;
  z-index: 2;
  width: min(1180px, 100%);
  min-height: 690px;
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(420px, 0.85fr);
  border: 1px solid rgba(224, 250, 244, 0.14);
  border-radius: 26px;
  overflow: hidden;
  background: rgba(255, 255, 255, 0.04);
  backdrop-filter: blur(10px);
  box-shadow: 0 40px 90px -24px rgba(2, 14, 20, 0.6);
}

.brand-panel {
  position: relative;
  isolation: isolate;
  overflow: hidden;
  padding: 44px 50px 36px;
  color: #edfbf8;
  background: linear-gradient(148deg, rgba(13, 44, 60, 0.96) 0%, rgba(9, 34, 47, 0.99) 58%, rgba(11, 54, 56, 0.97) 100%);
}

.brand-panel::after {
  content: "";
  position: absolute;
  z-index: -1;
  width: 520px;
  height: 520px;
  right: -290px;
  bottom: -320px;
  border: 1px solid rgba(116, 222, 201, 0.16);
  border-radius: 50%;
  box-shadow: 0 0 0 74px rgba(116, 222, 201, 0.035), 0 0 0 148px rgba(116, 222, 201, 0.02);
}

.brand-orbit {
  position: absolute;
  z-index: -1;
  width: 420px;
  height: 420px;
  right: -150px;
  top: -170px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(67, 198, 176, 0.16), transparent 68%);
}

.brand-lockup {
  display: flex;
  align-items: center;
  gap: 14px;
}

.brand-lockup strong,
.brand-lockup small {
  display: block;
}

.brand-lockup strong {
  font-size: 17px;
  font-weight: 700;
  letter-spacing: 0.1em;
}

.brand-lockup small {
  margin-top: 3px;
  color: #93c2ba;
  font-size: 11px;
  letter-spacing: 0.04em;
}

.brand-mark {
  width: 46px;
  height: 46px;
  display: grid;
  place-items: center;
  color: #dffff8;
  border: 1px solid rgba(226, 255, 249, 0.24);
  border-radius: 14px;
  background: rgba(232, 255, 250, 0.07);
}

.brand-mark svg {
  width: 26px;
  height: 26px;
}

.brand-copy {
  margin-top: 74px;
  max-width: 570px;
}

.system-state {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #8ec7bc;
  font-size: 12px;
  letter-spacing: 0.02em;
}

.system-state span {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #5dd5bd;
  box-shadow: 0 0 0 6px rgba(93, 213, 189, 0.12);
  animation: node-breathe 2.8s ease-in-out infinite;
}

.brand-copy h1 {
  max-width: 520px;
  margin: 20px 0 14px;
  font-family: var(--med-font-display);
  font-size: clamp(36px, 4.2vw, 56px);
  font-weight: 800;
  line-height: 1.08;
  letter-spacing: -0.04em;
  text-wrap: balance;
}

.brand-copy > p:last-child {
  max-width: 480px;
  color: #a9cec8;
  font-size: 15px;
  line-height: 1.75;
}

.care-flow {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin-top: 44px;
  max-width: 570px;
}

.care-flow > div {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 13px 14px;
  border: 1px solid rgba(203, 247, 238, 0.1);
  border-radius: 13px;
  background: rgba(234, 255, 251, 0.05);
  transition: border-color var(--med-motion-base) var(--med-ease-out), background var(--med-motion-base) var(--med-ease-out);
}

.care-flow > div:hover {
  border-color: rgba(120, 226, 205, 0.28);
  background: rgba(234, 255, 251, 0.09);
}

.care-flow i {
  font-style: normal;
  color: #5ec9b6;
  font-size: 11px;
  font-variant-numeric: tabular-nums;
  letter-spacing: 0.06em;
}

.care-flow b,
.care-flow small {
  display: block;
}

.care-flow b {
  font-size: 13px;
  font-weight: 600;
}

.care-flow small {
  margin-top: 4px;
  color: #8eb5af;
  font-size: 11px;
}

.trust-row {
  position: absolute;
  left: 50px;
  right: 50px;
  bottom: 36px;
  display: flex;
  gap: 22px;
  color: #a6cac4;
  font-size: 12px;
}

.trust-row span {
  display: flex;
  align-items: center;
  gap: 7px;
}

.trust-row .el-icon {
  color: #5ec9b6;
}

.hospital-network {
  position: absolute;
  z-index: -1;
  right: 40px;
  top: 50px;
  width: 230px;
  height: 150px;
  opacity: 0.55;
}

.network-line {
  position: absolute;
  height: 1px;
  background: rgba(111, 218, 198, 0.3);
  transform-origin: left center;
}

.line-one {
  width: 145px;
  left: 22px;
  top: 78px;
  transform: rotate(-19deg);
}

.line-two {
  width: 118px;
  left: 87px;
  top: 32px;
  transform: rotate(48deg);
}

.node {
  position: absolute;
  width: 12px;
  height: 12px;
  border: 2px solid #71d5c1;
  border-radius: 50%;
  background: var(--deep-2);
  box-shadow: 0 0 0 7px rgba(113, 213, 193, 0.08);
  animation: node-breathe 3s ease-in-out infinite;
}

.node-one { left: 15px; top: 68px; }
.node-two { left: 158px; top: 16px; animation-delay: 0.7s; }
.node-three { right: 5px; bottom: 8px; animation-delay: 1.4s; }

.login-panel {
  padding: 56px 54px 36px;
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.04), transparent 120px),
    var(--porcelain);
  display: flex;
  flex-direction: column;
}

.mobile-brand {
  display: none;
}

.login-heading h2 {
  margin: 0;
  color: var(--ink);
  font-family: var(--med-font-display);
  font-size: 30px;
  font-weight: 800;
  letter-spacing: -0.025em;
}

.login-heading p {
  margin: 9px 0 34px;
  color: var(--muted);
  font-size: 13px;
}

.login-form :deep(.el-form-item) {
  margin-bottom: 22px;
}

.login-form :deep(.el-form-item__label) {
  padding-bottom: 8px;
  color: #334d57;
  font-size: 13px;
  font-weight: 600;
}

.login-form :deep(.el-input__wrapper) {
  min-height: 50px;
  padding: 0 14px;
  border-radius: 12px;
  background: #fbfdfe;
  box-shadow: 0 0 0 1px var(--line) inset;
  transition: box-shadow var(--med-motion-base) var(--med-ease-out), background var(--med-motion-base) var(--med-ease-out);
}

.login-form :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px rgba(13, 138, 124, 0.42) inset;
}

.login-form :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 2px var(--teal) inset, 0 0 0 5px rgba(13, 138, 124, 0.1);
}

.login-form :deep(.el-input__prefix) {
  color: var(--teal);
}

.login-button {
  width: 100%;
  height: 50px;
  margin-top: 2px;
  border: 0;
  border-radius: 12px;
  background: linear-gradient(180deg, #0e9485 0%, #0a7d71 100%);
  font-weight: 700;
  letter-spacing: 0.05em;
  box-shadow: 0 12px 26px -8px rgba(13, 138, 124, 0.5);
  transition: background var(--med-motion-base) var(--med-ease-out), transform var(--med-motion-base) var(--med-ease-out), box-shadow var(--med-motion-base) var(--med-ease-out);
}

.login-button:hover {
  background: linear-gradient(180deg, #0c887a 0%, #086f65 100%);
  transform: translateY(-1px);
  box-shadow: 0 16px 30px -8px rgba(13, 138, 124, 0.6);
}

.login-button:active {
  transform: translateY(0);
}

.demo-accounts {
  margin-top: 32px;
  padding-top: 26px;
  border-top: 1px solid var(--line);
}

.demo-heading {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 13px;
}

.demo-heading b {
  font-size: 13px;
  color: #334d57;
}

.demo-heading span {
  font-size: 11px;
  color: #809297;
}

.account-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.account {
  appearance: none;
  min-height: 62px;
  display: grid;
  grid-template-columns: 38px 1fr 18px;
  align-items: center;
  gap: 11px;
  padding: 9px 12px;
  border: 1px solid var(--line);
  border-radius: 13px;
  background: #f2f8f7;
  color: var(--ink);
  text-align: left;
  cursor: pointer;
  transition: border-color var(--med-motion-base) var(--med-ease-out), background var(--med-motion-base) var(--med-ease-out), transform var(--med-motion-base) var(--med-ease-out), box-shadow var(--med-motion-base) var(--med-ease-out);
}

.account:hover,
.account:focus-visible {
  border-color: rgba(13, 138, 124, 0.5);
  background: #eaf6f3;
  outline: none;
  transform: translateY(-2px);
  box-shadow: 0 10px 22px -12px rgba(13, 124, 112, 0.35);
}

.account:focus-visible {
  box-shadow: 0 0 0 3px rgba(13, 138, 124, 0.14), 0 10px 22px -12px rgba(13, 124, 112, 0.35);
}

.account > span:nth-child(2) {
  min-width: 0;
}

.account b,
.account small {
  display: block;
}

.account b {
  font-size: 12px;
  font-weight: 650;
}

.account small {
  margin-top: 3px;
  color: #75898e;
  font-family: var(--med-font-data);
  font-size: 11px;
}

.account-arrow {
  color: #7b918e;
  transition: transform var(--med-motion-base) var(--med-ease-out), color var(--med-motion-base) var(--med-ease-out);
}

.account:hover .account-arrow {
  color: var(--teal);
  transform: translateX(3px);
}

.role-icon {
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  border-radius: 11px;
  font-size: 12px;
  font-weight: 700;
}

.role-icon.patient,
.role-icon.nurse {
  color: #076c61;
  background: #d8f1eb;
}

.role-icon.doctor {
  color: #2f5c66;
  background: #dcebed;
}

.role-icon.supervisor {
  color: #9a4a39;
  background: #f5e2dd;
}

.login-footer {
  margin-top: auto;
  padding-top: 26px;
  text-align: center;
}

.register-link {
  color: var(--teal);
  font-weight: 600;
}

.login-footer p {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  margin-top: 9px;
  color: #87989b;
  font-size: 10px;
}

.login-footer p .el-icon {
  color: var(--teal);
}

@keyframes ecg-trace {
  0% {
    stroke-dashoffset: 1400;
  }
  55% {
    stroke-dashoffset: 0;
  }
  100% {
    stroke-dashoffset: 0;
  }
}

@keyframes node-breathe {
  50% {
    opacity: 0.48;
    transform: scale(0.82);
  }
}

@media (max-width: 960px) {
  .login-page {
    padding: 24px;
  }
  .login-shell {
    grid-template-columns: minmax(0, 1fr) minmax(390px, 0.9fr);
  }
  .brand-panel {
    padding: 34px;
  }
  .brand-copy {
    margin-top: 56px;
  }
  .brand-copy h1 {
    font-size: 40px;
  }
  .care-flow {
    grid-template-columns: 1fr;
  }
  .care-flow > div:nth-child(n+4) {
    display: none;
  }
  .trust-row {
    left: 34px;
    right: 34px;
    gap: 12px;
  }
  .login-panel {
    padding: 46px 38px 30px;
  }
}

@media (max-width: 640px) {
  .login-page {
    display: block;
    padding: 0;
    background: var(--porcelain);
  }
  .vital-grid,
  .hospital-network,
  .page-glow {
    display: none;
  }
  .ecg-wave {
    position: absolute;
    left: 0;
    right: 0;
    top: 0;
    height: 130px;
    opacity: 0.14;
  }
  .login-shell {
    min-height: 100dvh;
    display: block;
    border: 0;
    border-radius: 0;
    box-shadow: none;
    background: transparent;
    backdrop-filter: none;
  }
  .brand-panel {
    min-height: 192px;
    padding: 26px 22px;
  }
  .brand-lockup,
  .care-flow,
  .trust-row {
    display: none;
  }
  .brand-copy {
    margin-top: 40px;
  }
  .brand-copy h1 {
    margin: 10px 0 8px;
    font-size: 30px;
  }
  .brand-copy > p:last-child {
    font-size: 12px;
    line-height: 1.55;
  }
  .login-panel {
    min-height: calc(100dvh - 192px);
    margin-top: -16px;
    padding: 30px 22px 26px;
    border-radius: 18px 18px 0 0;
  }
  .mobile-brand {
    display: block;
    margin-bottom: 8px;
    color: var(--teal);
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.12em;
  }
  .login-heading p {
    margin-bottom: 28px;
  }
  .account-grid {
    grid-template-columns: 1fr 1fr;
  }
  .login-footer {
    margin-top: 28px;
  }
}

@media (max-width: 380px) {
  .account-grid {
    grid-template-columns: 1fr;
  }
  .login-panel {
    padding-inline: 18px;
  }
}

@media (max-height: 720px) and (min-width: 641px) {
  .login-page {
    align-items: start;
  }
  .login-shell {
    min-height: 620px;
  }
  .brand-copy {
    margin-top: 42px;
  }
  .care-flow {
    margin-top: 24px;
  }
  .login-panel {
    padding-top: 36px;
  }
  .login-heading p {
    margin-bottom: 24px;
  }
  .demo-accounts {
    margin-top: 20px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .ecg-wave path,
  .node,
  .system-state span {
    animation: none !important;
  }
  .ecg-wave path {
    stroke-dashoffset: 0;
  }
  .login-button,
  .account {
    transition: none !important;
  }
  .login-button:hover,
  .account:hover {
    transform: none;
  }
}
</style>
