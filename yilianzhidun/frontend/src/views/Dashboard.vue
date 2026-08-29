<template>
  <main class="role-dashboard">
    <PageHeader :eyebrow="roleCopy.eyebrow" :title="roleCopy.title" :description="roleCopy.description">
      <template #actions>
        <el-button v-if="!userStore.isPatient" type="primary" @click="go('/ai-cockpit')">
          <el-icon><Cpu /></el-icon>进入 AI 驾驶舱
        </el-button>
      </template>
    </PageHeader>

    <section v-if="userStore.isPatient" class="dashboard-view patient-home">
      <article class="focus-card patient-focus">
        <div>
          <span class="section-kicker">当前转诊</span>
          <h2>从申请到接诊，每一步都清楚可查</h2>
          <p>系统会在医院确认、材料补充和接诊安排发生变化时及时提醒您。</p>
        </div>
        <div class="focus-action">
          <span>下一步行动</span>
          <strong>{{ stats.referrals ? '查看最新转诊进展' : '建立转诊申请' }}</strong>
          <el-button type="primary" @click="go('/patient/referrals')">查看转诊追踪</el-button>
        </div>
      </article>
      <div class="metric-grid">
        <MetricTile label="个人病历" :value="stats.records" helper="已安全归档" />
        <MetricTile label="转诊记录" :value="stats.referrals" helper="全流程可追踪" />
        <MetricTile label="有效授权" :value="stats.logs" helper="可随时管理" />
      </div>
      <section class="workspace-grid">
        <article class="med-panel action-panel">
          <div class="panel-heading"><div><span class="section-kicker">常用服务</span><h2>健康服务入口</h2></div></div>
          <div class="action-list">
            <button v-for="item in patientActions" :key="item.path" class="action-row" @click="go(item.path)">
              <span class="action-icon"><el-icon><component :is="item.icon" /></el-icon></span>
              <span><strong>{{ item.title }}</strong><small>{{ item.desc }}</small></span><el-icon><ArrowRight /></el-icon>
            </button>
          </div>
        </article>
        <article class="med-panel trust-panel">
          <span class="section-kicker">可信交接</span><h2>隐私与授权由您掌控</h2>
          <p>病历仅在授权范围和有效期内提供给参与转诊的医务人员，关键操作留有审计记录。</p>
          <div class="trust-items"><span>国密保护</span><span>最小授权</span><span>操作留痕</span></div>
        </article>
      </section>
    </section>

    <section v-else-if="userStore.isDoctor" class="dashboard-view doctor-home">
      <div class="metric-grid four">
        <MetricTile label="管理患者" :value="stats.patients" helper="当前授权范围" />
        <MetricTile label="病历资料" :value="stats.records" helper="待核验与已归档" />
        <MetricTile label="转诊任务" :value="stats.referrals" helper="全状态合计" />
        <MetricTile label="待办提醒" :value="stats.logs" helper="建议优先处理" tone="warning" />
      </div>
      <section class="workspace-grid doctor-grid">
        <article class="focus-card ai-card">
          <div><span class="section-kicker ai">辅助决策 · 人工确认</span><h2>AI 病情分析</h2><p>汇总病情要点、识别急症风险，并给出带解释的医院推荐。所有结果须由医务人员复核。</p></div>
          <div class="ai-steps"><span>01 病情结构化</span><span>02 风险分层</span><span>03 推荐解释</span><span>04 生成交接报告</span></div>
          <el-button type="primary" @click="go('/ai-cockpit')">开始辅助分析</el-button>
        </article>
        <article class="med-panel queue-panel">
          <div class="panel-heading"><div><span class="section-kicker">临床队列</span><h2>转诊交接任务</h2></div><StatusBadge status="HOSPITAL_REVIEW" /></div>
          <p class="muted">聚焦待补充、待接收与超时风险病例。</p>
          <button class="plain-link" @click="go('/doctor/pending')">进入接诊队列 <ArrowRight class="mini-icon" /></button>
        </article>
      </section>
    </section>

    <section v-else-if="userStore.isNurse" class="dashboard-view nurse-home">
      <div class="metric-grid four"><MetricTile label="在院患者" :value="stats.patients" helper="当前护理范围" /><MetricTile label="今日护理" :value="stats.records" helper="已记录任务" /><MetricTile label="待执行医嘱" :value="stats.referrals" helper="需按时核验" tone="warning" /><MetricTile label="交接待办" :value="stats.logs" helper="跨科室协同" /></div>
      <section class="workspace-grid">
        <article class="focus-card nurse-focus"><div><span class="section-kicker">今日重点</span><h2>转诊交接任务</h2><p>先核对患者身份与材料，再完成接收、护理记录和异常上报。</p></div><div class="step-line"><span>身份核验</span><i></i><span>材料确认</span><i></i><span>执行记录</span></div><el-button type="primary" @click="go('/nurse/tasks')">处理任务队列</el-button></article>
        <article class="med-panel"><span class="section-kicker">安全提示</span><h2>执行前双重核对</h2><p class="muted">涉及患者身份、用药和转诊目的地的信息，均需以系统记录与患者信息双向核对。</p><button class="plain-link" @click="go('/nurse/coordination')">查看交接工作台 <ArrowRight class="mini-icon" /></button></article>
      </section>
    </section>

    <section v-else-if="userStore.isHospitalAdmin || userStore.isDepartmentAdmin" class="dashboard-view admin-home">
      <div class="metric-grid four"><MetricTile label="覆盖患者" :value="stats.patients" helper="机构数据权限内" /><MetricTile label="病历资料" :value="stats.records" helper="可信归档总量" /><MetricTile label="流转中转诊" :value="stats.referrals" helper="需持续跟进" /><MetricTile label="审批待办" :value="stats.logs" helper="按权限分级处理" tone="warning" /></div>
      <section class="workspace-grid admin-grid">
        <article class="focus-card admin-focus"><div><span class="section-kicker">分级审批</span><h2>待审批转诊</h2><p>按医院与科室职责处理接收能力、科室匹配和材料完整性，操作全程留痕。</p></div><el-button type="primary" @click="go('/organization/referrals')">进入审批队列</el-button></article>
        <article class="med-panel"><span class="section-kicker">资源视图</span><h2>组织与接诊能力</h2><p class="muted">维护医院、科室与人员关系，为推荐与审批提供可信基础数据。</p><button v-if="userStore.isHospitalAdmin" class="plain-link" @click="go('/organization/manage')">管理组织资料 <ArrowRight class="mini-icon" /></button></article>
      </section>
    </section>

    <section v-else class="dashboard-view supervisor-home">
      <div class="metric-grid four"><MetricTile label="平台患者" :value="stats.patients" helper="脱敏聚合视图" /><MetricTile label="可信病历" :value="stats.records" helper="审计范围内" /><MetricTile label="转诊总量" :value="stats.referrals" helper="全流程监测" /><MetricTile label="审计事件" :value="stats.logs" helper="需关注异常" tone="warning" /></div>
      <section class="workspace-grid supervisor-grid">
        <article class="focus-card supervisor-focus"><div><span class="section-kicker">监管态势</span><h2>审计与异常</h2><p>发现超时、越权、反复退回和适配器异常，快速追溯关键操作证据。</p></div><el-button type="primary" @click="go('/supervisor/monitor')">打开转诊监控</el-button></article>
        <article class="med-panel adapter-panel"><div class="panel-heading"><div><span class="section-kicker">外部能力</span><h2>适配器状态</h2></div><span class="mock-label">演示环境</span></div><div class="adapter-row"><span>FISCO BCOS 存证</span><b>模拟适配器</b></div><div class="adapter-row"><span>身份核验服务</span><b>模拟适配器</b></div><div class="adapter-row"><span>AI 辅助分析</span><b class="ready">接口已配置</b></div></article>
      </section>
    </section>

    <section v-if="preservedActions.length" class="med-panel preserved-actions" aria-labelledby="preserved-actions-title">
      <div class="panel-heading"><div><h2 id="preserved-actions-title">原有快捷功能</h2><p class="muted">保留原版本的常用业务入口，功能与接口不作删改。</p></div></div>
      <div class="action-list">
        <button v-for="item in preservedActions" :key="item.path" class="action-row" @click="go(item.path)">
          <span class="action-icon"><el-icon><component :is="item.icon" /></el-icon></span>
          <span><strong>{{ item.title }}</strong><small>{{ item.desc }}</small></span><el-icon><ArrowRight /></el-icon>
        </button>
      </div>
    </section>
  </main>
</template>

<script setup>
import { computed, onMounted, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight, Bell, Connection, Cpu, Document, Edit, Link, Lock, Search, Tickets, Upload, UserFilled, View } from '@element-plus/icons-vue'
import api from '../api'
import { useUserStore } from '../store/user'
import MetricTile from '../components/product/MetricTile.vue'
import PageHeader from '../components/product/PageHeader.vue'
import StatusBadge from '../components/product/StatusBadge.vue'

const router = useRouter()
const userStore = useUserStore()
const stats = reactive({ patients: 0, records: 0, referrals: 0, logs: 0 })
const roleCopy = computed(() => {
  if (userStore.isPatient) return { eyebrow: '可信就医助手', title: `${userStore.realName || '您好'}，您的转诊进展在这里`, description: '查看材料、授权与接诊安排，重要变化会集中提示。' }
  if (userStore.isDoctor) return { eyebrow: '临床协同工作台', title: '让急救转诊判断更快、更有依据', description: 'AI 提供辅助分析，最终诊疗与转诊决定由医务人员确认。' }
  if (userStore.isNurse) return { eyebrow: '护理协同工作台', title: '聚焦今天需要完成的交接', description: '核验身份、执行护理任务并完整记录异常。' }
  if (userStore.isHospitalAdmin || userStore.isDepartmentAdmin) return { eyebrow: '机构运营工作台', title: '让每一笔转诊审批责任清晰', description: '按组织权限处理审批、接收能力与资源配置。' }
  return { eyebrow: '可信监管驾驶舱', title: '从全局发现风险并追溯证据', description: '监测转诊时效、权限使用、审计事件与外部适配器状态。' }
})
const patientActions = [
  { path: '/patient/records', title: '我的病历', desc: '查看已归档医疗资料', icon: Document },
  { path: '/patient/referrals', title: '转诊追踪', desc: '查看当前进度和下一步', icon: Connection },
  { path: '/patient/authorizations', title: '病历授权', desc: '管理访问范围与期限', icon: Lock },
  { path: '/patient/face-register', title: '身份核验', desc: '维护可信身份信息', icon: UserFilled }
]
const preservedActions = computed(() => {
  if (userStore.isDoctor) return [
    { path: '/doctor/records', title: '病历查看', desc: '查看患者授权病历', icon: View },
    { path: '/doctor/upload', title: '病历上传', desc: '上传患者新病历', icon: Upload },
    { path: '/doctor/referral-create', title: '发起转诊', desc: '创建普通或紧急转诊', icon: Edit },
    { path: '/doctor/pending', title: '待接收转诊', desc: '处理接诊与补充材料', icon: Connection }
  ]
  if (userStore.isNurse) return [
    { path: '/nurse/tasks', title: '任务清单', desc: '查看待执行医嘱', icon: Bell },
    { path: '/nurse/patients', title: '患者核验', desc: '核验患者身份信息', icon: UserFilled },
    { path: '/nurse/inpatient', title: '住院护理', desc: '执行医嘱并记录护理', icon: Document },
    { path: '/nurse/coordination', title: '转诊衔接', desc: '处理转入与转出交接', icon: Connection }
  ]
  if (userStore.isSupervisor) return [
    { path: '/supervisor/transactions', title: '链上交易', desc: '查看可信存证记录', icon: Link },
    { path: '/supervisor/logs', title: '操作日志', desc: '审计平台关键操作', icon: Tickets },
    { path: '/supervisor/trace', title: '签名溯源', desc: '核验签名与审批证据', icon: Search },
    { path: '/supervisor/monitor', title: '转诊监控', desc: '查看超时与异常流转', icon: View }
  ]
  return []
})
const go = path => router.push(path)

onMounted(async () => {
  try {
    if (userStore.isPatient) {
      const [recordsResponse, referralsResponse, authorizationsResponse] = await Promise.all([
        api.getPatientRecords(),
        api.getMyReferrals(),
        api.getMyAuthorizations()
      ])
      const records = recordsResponse.data || []
      const referrals = referralsResponse.data || []
      const authorizations = authorizationsResponse.data || []
      Object.assign(stats, {
        patients: 1,
        records: records.length,
        referrals: referrals.length,
        logs: authorizations.filter(item => item.status === 'ACTIVE').length
      })
    } else if (userStore.isNurse) {
      const { data } = await api.getNurseStats()
      Object.assign(stats, { patients: data?.inpatients || 0, records: data?.todayNursing || 0, referrals: data?.pendingOrders || 0, logs: data?.tasks || 0 })
    } else {
      const { data } = await api.getDashboardStats()
      if (data) Object.assign(stats, data)
    }
  } catch { /* 空状态保持为零，避免用虚构数据填充 */ }
})
</script>

<style scoped>
.role-dashboard {
  display: grid;
  gap: var(--med-space-6);
  padding-bottom: var(--med-space-10);
}

.dashboard-view {
  display: grid;
  gap: var(--med-space-6);
  animation: dashboard-in var(--med-motion-slow) var(--med-ease-out);
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--med-space-4);
}

.metric-grid.four {
  grid-template-columns: repeat(4, minmax(0, 1fr));
}

.workspace-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.55fr) minmax(280px, 0.8fr);
  gap: var(--med-space-5);
  align-items: stretch;
}

.focus-card,
.med-panel {
  border: 1px solid var(--med-border);
  border-radius: var(--med-radius-panel);
  background: var(--med-surface);
  box-shadow: var(--med-shadow-card);
  padding: clamp(24px, 3vw, 38px);
}

.focus-card {
  display: grid;
  align-content: space-between;
  gap: var(--med-space-6);
  min-height: 230px;
  background: linear-gradient(150deg, var(--med-surface) 0%, var(--med-surface-muted) 100%);
  position: relative;
  overflow: hidden;
}

.focus-card::after {
  content: "";
  position: absolute;
  width: 190px;
  height: 190px;
  right: -74px;
  top: -86px;
  border: 30px solid var(--med-accent-soft);
  border-radius: 50%;
  pointer-events: none;
}

h2 {
  margin: 7px 0 10px;
  color: var(--med-ink);
  font-family: var(--med-font-display);
  font-size: clamp(20px, 2vw, 27px);
  line-height: 1.25;
  letter-spacing: -0.02em;
}

p {
  margin: 0;
  max-width: 720px;
  color: var(--med-ink-secondary);
  line-height: 1.8;
}

.section-kicker {
  color: var(--med-accent);
  font-size: var(--med-text-xs);
  font-weight: 800;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.section-kicker.ai {
  color: var(--med-ai);
}

.focus-action {
  display: flex;
  align-items: center;
  gap: var(--med-space-4);
  padding-top: var(--med-space-5);
  border-top: 1px solid var(--med-border);
}

.focus-action span {
  color: var(--med-ink-muted);
  font-size: var(--med-text-sm);
}

.focus-action strong {
  flex: 1;
  color: var(--med-ink);
}

.panel-heading {
  display: flex;
  justify-content: space-between;
  gap: var(--med-space-4);
  align-items: flex-start;
}

.action-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--med-space-3);
  margin-top: var(--med-space-5);
}

.action-row {
  appearance: none;
  border: 1px solid var(--med-border);
  background: var(--med-surface-raised);
  border-radius: var(--med-radius-card);
  display: grid;
  grid-template-columns: 42px 1fr auto;
  align-items: center;
  text-align: left;
  gap: 12px;
  padding: 15px;
  color: var(--med-ink);
  cursor: pointer;
  transition: border-color var(--med-motion-base) var(--med-ease-out), transform var(--med-motion-base) var(--med-ease-out), background var(--med-motion-base) var(--med-ease-out), box-shadow var(--med-motion-base) var(--med-ease-out);
}

.action-row:hover {
  border-color: var(--med-border-strong);
  background: var(--med-accent-softer);
  transform: translateY(-2px);
  box-shadow: var(--med-shadow-card);
}

.action-row small {
  display: block;
  margin-top: 4px;
  color: var(--med-ink-muted);
}

.action-icon {
  display: grid;
  place-items: center;
  width: 42px;
  height: 42px;
  border-radius: 12px;
  color: var(--med-accent);
  background: var(--med-accent-soft);
  font-size: 19px;
}

.trust-panel {
  background: linear-gradient(160deg, var(--med-accent) 0%, var(--med-accent-active) 100%);
  border-color: transparent;
}

.trust-panel h2,
.trust-panel p,
.trust-panel .section-kicker {
  color: var(--med-on-accent);
}

.trust-panel p {
  opacity: 0.8;
}

.trust-items {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 28px;
}

.trust-items span {
  color: var(--med-on-accent);
  border: 1px solid rgba(255, 255, 255, 0.22);
  border-radius: 999px;
  padding: 7px 11px;
  font-size: 12px;
}

.ai-card {
  background: linear-gradient(150deg, var(--med-surface) 20%, var(--med-ai-soft));
}

.ai-steps {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.ai-steps span {
  border: 1px solid rgba(14, 116, 144, 0.18);
  background: rgba(255, 255, 255, 0.66);
  color: var(--med-ai);
  border-radius: 999px;
  padding: 7px 11px;
  font-size: 12px;
  font-weight: 700;
}

.muted {
  color: var(--med-ink-muted);
}

.plain-link {
  border: 0;
  background: transparent;
  padding: 0;
  margin-top: 26px;
  color: var(--med-accent);
  font: inherit;
  font-weight: 750;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  transition: gap var(--med-motion-fast) var(--med-ease-out), color var(--med-motion-base) var(--med-ease-out);
}

.plain-link:hover {
  gap: 10px;
  color: var(--med-accent-hover);
}

.mini-icon {
  width: 15px;
}

.step-line {
  display: flex;
  align-items: center;
  color: var(--med-accent);
  font-size: 13px;
  font-weight: 700;
}

.step-line i {
  width: 35px;
  height: 1px;
  margin: 0 10px;
  background: var(--med-border-strong);
}

.mock-label,
.adapter-row b {
  border-radius: 999px;
  padding: 5px 9px;
  font-size: 11px;
  color: var(--med-warning);
  background: var(--med-warning-soft);
}

.adapter-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 14px 0;
  border-top: 1px solid var(--med-border);
  color: var(--med-ink-secondary);
}

.adapter-row b.ready {
  color: var(--med-success);
  background: var(--med-success-soft);
}

.preserved-actions {
  padding: clamp(22px, 2.5vw, 30px);
}

.preserved-actions .action-list {
  grid-template-columns: repeat(4, minmax(0, 1fr));
}

.preserved-actions h2 {
  font-size: 20px;
}

@keyframes dashboard-in {
  from {
    opacity: 0;
    transform: translateY(8px);
  }
}

@media (max-width: 1100px) {
  .metric-grid.four {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .workspace-grid {
    grid-template-columns: 1fr;
  }
  .preserved-actions .action-list {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 720px) {
  .metric-grid,
  .metric-grid.four,
  .action-list {
    grid-template-columns: 1fr;
  }
  .focus-action {
    align-items: stretch;
    flex-direction: column;
  }
  .role-dashboard {
    gap: var(--med-space-4);
  }
  .focus-card,
  .med-panel {
    padding: 22px;
    border-radius: var(--med-radius-card);
  }
  .step-line {
    flex-wrap: wrap;
    gap: 8px;
  }
  .step-line i {
    display: none;
  }
}

@media (prefers-reduced-motion: reduce) {
  .dashboard-view {
    animation: none;
  }
  .action-row:hover {
    transform: none;
  }
}
</style>
