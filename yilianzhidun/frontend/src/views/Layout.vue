<template>
  <a class="skip-link" href="#main-content">跳到主要内容</a>
  <div v-if="userStore.isPatient" class="patient-shell">
    <PatientHeader :items="patientItems">
      <template #account><ProductTopbar class="patient-account" :meta="pageMeta" :name="userStore.realName" :role-label="roleLabel" @logout="handleLogout" @profile="goProfile" /></template>
    </PatientHeader>
    <main id="main-content" class="patient-content">
      <RouterView v-slot="{ Component, route: currentRoute }"><Transition name="route-shift" mode="out-in"><component :is="Component" :key="currentRoute.path" /></Transition></RouterView>
    </main>
  </div>

  <div v-else class="staff-shell">
    <StaffSidebar :groups="navigationGroups" :collapsed="collapsed" @toggle="collapsed = !collapsed" />
    <div class="staff-stage">
      <ProductTopbar :meta="pageMeta" :name="userStore.realName" :role-label="roleLabel" @logout="handleLogout" @profile="goProfile" />
      <main id="main-content" class="staff-content">
        <RouterView v-slot="{ Component, route: currentRoute }"><Transition name="route-shift" mode="out-in"><component :is="Component" :key="currentRoute.path" /></Transition></RouterView>
      </main>
    </div>
  </div>

  <!-- AI 医疗对话弹窗（患者端） -->
  <template v-if="userStore.isPatient">
    <el-dialog v-model="aiVisible" width="520px" class="med-dialog ai-med-dialog" append-to-body>
      <template #header>
        <div class="ai-dialog-header">
          <el-icon><ChatDotRound /></el-icon>
          <span>AI 医疗助手</span>
        </div>
      </template>
      <div ref="aiScroll" class="ai-chat-box">
        <div v-if="aiMessages.length === 0" class="ai-empty">
          <div class="ai-empty-icon">
            <el-icon :size="48"><ChatDotRound /></el-icon>
          </div>
          <p>你好，我是 AI 医疗助手</p>
          <p class="ai-empty-tip">基于 RAG 检索增强，可咨询转诊规范、诊疗参考等问题，支持连续追问</p>
        </div>
        <div v-for="(m, i) in aiMessages" :key="i" :class="['ai-msg', m.role]">
          <div v-if="m.role === 'assistant'" class="ai-avatar">
            <el-icon><Service /></el-icon>
          </div>
          <div class="ai-bubble">{{ m.content }}</div>
        </div>
        <div v-if="aiLoading" class="ai-msg assistant">
          <div class="ai-avatar">
            <el-icon><Service /></el-icon>
          </div>
          <div class="ai-bubble ai-typing">
            <span class="dot"></span>
            <span class="dot"></span>
            <span class="dot"></span>
          </div>
        </div>
      </div>
      <div class="ai-input-row">
        <el-input
          v-model="aiQuestion"
          type="textarea"
          :rows="2"
          resize="none"
          placeholder="输入问题，Enter 发送，Shift+Enter 换行"
          @keydown.enter.exact.prevent="askAI"
        />
        <el-button type="primary" :loading="aiLoading" class="ai-send-btn" @click="askAI">
          <el-icon><Promotion /></el-icon>
        </el-button>
      </div>
      <template #footer>
        <el-button :disabled="aiMessages.length === 0" @click="clearChat">清空对话</el-button>
        <el-button @click="aiVisible = false">关闭</el-button>
      </template>
    </el-dialog>
    <button type="button" class="ai-fab" aria-label="打开 AI 医疗助手" @click="aiVisible = true">
      <el-icon :size="24"><ChatDotRound /></el-icon>
    </button>
  </template>
</template>

<script setup>
import { computed, nextTick, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ChatDotRound, Promotion, Service } from '@element-plus/icons-vue'
import { useUserStore } from '../store/user'
import { getNavigationGroups, getPageMeta } from '../config/navigation'
import api from '../api'
import StaffSidebar from '../components/shell/StaffSidebar.vue'
import PatientHeader from '../components/shell/PatientHeader.vue'
import ProductTopbar from '../components/shell/ProductTopbar.vue'

const route=useRoute();const router=useRouter();const userStore=useUserStore();const collapsed=ref(false)
const navigationGroups=computed(()=>getNavigationGroups(userStore.role))
const patientItems=computed(()=>navigationGroups.value.flatMap(group=>group.items).filter(item=>item.path!=='/dashboard'))
const pageMeta=computed(()=>getPageMeta(route.path))
const roleLabel=computed(()=>({PATIENT:'患者',DOCTOR:'医生',NURSE:'护士',HOSPITAL_ADMIN:'医院管理员',DEPARTMENT_ADMIN:'科室管理员',SUPERVISOR:'监管人员'}[userStore.role]||'平台用户'))
const handleLogout=()=>{userStore.logout();router.push('/login')}
const goProfile=()=>router.push(userStore.isPatient?'/patient/profile':'/dashboard')

const aiVisible = ref(false)
const aiQuestion = ref('')
const aiLoading = ref(false)
const aiMessages = ref([])
const aiScroll = ref(null)

const scrollToBottom = () => {
  nextTick(() => {
    if (aiScroll.value) aiScroll.value.scrollTop = aiScroll.value.scrollHeight
  })
}

const askAI = async () => {
  const q = aiQuestion.value.trim()
  if (!q || aiLoading.value) return
  aiMessages.value.push({ role: 'user', content: q })
  aiQuestion.value = ''
  aiLoading.value = true
  scrollToBottom()
  try {
    const history = aiMessages.value.map(m => ({ role: m.role, content: m.content }))
    const res = await api.chat(history)
    aiMessages.value.push({ role: 'assistant', content: res.data.answer })
  } catch {
    aiMessages.value.push({ role: 'assistant', content: '抱歉，回答失败，请稍后重试！' })
  } finally {
    aiLoading.value = false
    scrollToBottom()
  }
}

const clearChat = () => { aiMessages.value = [] }
</script>

<style scoped>
.skip-link {
  position: fixed;
  left: 16px;
  top: 10px;
  padding: 10px 14px;
  color: var(--med-on-accent);
  background: var(--med-accent);
  border-radius: 10px;
  transform: translateY(-150%);
  z-index: 999;
}

.skip-link:focus {
  transform: translateY(0);
}

.staff-shell {
  display: flex;
  min-height: 100dvh;
  background: var(--med-page-deep);
}

.staff-stage {
  min-width: 0;
  flex: 1;
  background: var(--med-canvas-glow), var(--med-page);
}

.staff-content,
.patient-content {
  min-height: calc(100dvh - 72px);
  padding: clamp(22px, 2.6vw, 40px);
  overflow-x: clip;
}

.patient-shell {
  min-height: 100dvh;
  background: var(--med-canvas-glow), var(--med-page);
}

.patient-content {
  max-width: 1504px;
  margin: 0 auto;
}

.patient-account :deep(.page-context),
.patient-account :deep(.top-icon) {
  display: none;
}

.patient-account {
  min-height: auto;
  padding: 0;
  background: transparent;
  border: 0;
  box-shadow: none;
  position: static;
}

.route-shift-enter-active,
.route-shift-leave-active {
  transition: opacity var(--med-motion-base) var(--med-ease-out), transform var(--med-motion-base) var(--med-ease-out);
}

.route-shift-enter-from {
  opacity: 0;
  transform: translateY(8px);
}

.route-shift-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}

@media (max-width: 768px) {
  .staff-content,
  .patient-content {
    padding: 16px 14px;
  }
  .route-shift-enter-from,
  .route-shift-leave-to {
    transform: none;
  }
}

@media (prefers-reduced-motion: reduce) {
  .route-shift-enter-active,
  .route-shift-leave-active {
    transition: none;
  }
  .route-shift-enter-from,
  .route-shift-leave-to {
    opacity: 1;
    transform: none;
  }
}

/* AI 医疗助手 */
.ai-dialog-header {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--med-ink, #16323f);
  font-weight: 600;
}

.ai-chat-box {
  height: 380px;
  overflow-y: auto;
  padding: 16px;
  background: rgba(13, 124, 112, 0.04);
  border: 1px solid rgba(13, 124, 112, 0.12);
  border-radius: 12px;
}

.ai-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: var(--med-muted, #6b7c86);
  text-align: center;
}

.ai-empty-icon {
  width: 80px;
  height: 80px;
  margin-bottom: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  color: var(--med-accent, #0d7c70);
  background: linear-gradient(135deg, rgba(13, 124, 112, 0.12) 0%, rgba(67, 198, 176, 0.12) 100%);
}

.ai-empty-tip {
  margin-top: 4px;
  max-width: 320px;
  font-size: 13px;
  color: var(--med-muted, #8a9aa3);
}

.ai-msg {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}

.ai-msg.user {
  flex-direction: row-reverse;
}

.ai-avatar {
  width: 36px;
  height: 36px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 10px;
  color: var(--med-accent, #0d7c70);
  background: linear-gradient(135deg, rgba(13, 124, 112, 0.12) 0%, rgba(67, 198, 176, 0.12) 100%);
}

.ai-bubble {
  max-width: 75%;
  padding: 12px 16px;
  border-radius: 12px;
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.6;
  font-size: 14px;
}

.ai-msg.user .ai-bubble {
  color: #fff;
  background: linear-gradient(135deg, #0d7c70 0%, #43c6b0 100%);
  border-bottom-right-radius: 4px;
}

.ai-msg.assistant .ai-bubble {
  color: var(--med-ink, #16323f);
  background: #fff;
  border: 1px solid rgba(13, 124, 112, 0.12);
  box-shadow: 0 2px 8px rgba(15, 40, 50, 0.06);
  border-bottom-left-radius: 4px;
}

.ai-typing {
  display: flex;
  gap: 4px;
  align-items: center;
  padding: 20px 16px;
}

.ai-typing .dot {
  width: 6px;
  height: 6px;
  background: #94a3b8;
  border-radius: 50%;
  animation: typing 1.4s infinite;
}

.ai-typing .dot:nth-child(2) { animation-delay: 0.2s; }
.ai-typing .dot:nth-child(3) { animation-delay: 0.4s; }

@keyframes typing {
  0%, 60%, 100% { transform: translateY(0); opacity: 0.5; }
  30% { transform: translateY(-6px); opacity: 1; }
}

.ai-input-row {
  display: flex;
  gap: 10px;
  margin-top: 16px;
  align-items: flex-end;
}

.ai-input-row :deep(.el-textarea__inner) {
  border-radius: 12px;
}

.ai-send-btn {
  width: 48px;
  height: 48px;
  padding: 0;
  border: none;
  border-radius: 12px;
}

.ai-fab {
  position: fixed;
  right: 36px;
  bottom: 36px;
  z-index: 1000;
  width: 60px;
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  cursor: pointer;
  border: none;
  border-radius: 18px;
  background: linear-gradient(135deg, #0d7c70 0%, #43c6b0 100%);
  box-shadow: 0 8px 24px rgba(13, 124, 112, 0.35);
  transition: transform 0.25s ease, box-shadow 0.25s ease;
}

.ai-fab:hover {
  transform: scale(1.08);
  box-shadow: 0 12px 32px rgba(13, 124, 112, 0.45);
}

@media (max-width: 768px) {
  .ai-fab {
    right: 18px;
    bottom: 18px;
  }
}
</style>
