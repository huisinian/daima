<template>
  <section class="patient-records-page" aria-labelledby="patient-records-title">
    <header class="page-header">
      <div>
        <h2 id="patient-records-title">我的病历</h2>
        <p>查看本人已归档的加密病历，打开详情时系统会自动完成解密与完整性校验。</p>
      </div>
      <el-tag class="record-count" type="info" effect="plain">
        {{ records.length }} 份病历
      </el-tag>
    </header>

    <div class="records-surface">
      <el-table
        :data="records"
        v-loading="loading"
        empty-text="暂无病历"
        class="records-table"
      >
        <el-table-column prop="id" label="编号" width="80" align="center" />
        <el-table-column label="类型" width="120">
          <template #default="{ row }">
            <el-tag :type="row.recordType === 'EMERGENCY' ? 'danger' : 'info'" effect="light">
              {{ recordTypeLabel(row.recordType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sm3Hash" label="SM3 摘要" min-width="220" show-overflow-tooltip />
        <el-table-column prop="chainTxHash" label="链上交易哈希" min-width="190" show-overflow-tooltip />
        <el-table-column label="保护状态" width="130">
          <template #default>
            <el-tag type="success" size="small">SM4 已加密</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="120" fixed="right" align="center">
          <template #default="{ row }">
            <el-button
              type="primary"
              link
              :loading="openingRecordId === row.id"
              :aria-label="`查看病历 ${row.id} 详情`"
              @click="openRecord(row)"
            >
              查看详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog
      v-model="dialogVisible"
      title="病历详情"
      width="min(720px, calc(100vw - 32px))"
      class="patient-record-dialog"
      destroy-on-close
      @closed="resetDetail"
    >
      <el-skeleton v-if="detailLoading" :rows="6" animated aria-label="正在解密并校验病历" />

      <div v-else-if="detailError" class="detail-error" role="alert">
        <el-alert
          title="病历暂时无法打开"
          :description="detailError"
          type="error"
          :closable="false"
          show-icon
        />
        <el-button type="primary" plain @click="retryDetail">重新尝试</el-button>
      </div>

      <article v-else-if="detail" class="record-detail">
        <div class="detail-status">
          <div>
            <strong>{{ recordTypeLabel(detail.recordType) }}病历</strong>
            <span>编号 #{{ detail.recordId }} · {{ formatTime(detail.createTime) }}</span>
          </div>
          <el-tag class="integrity-badge" :type="detail.integrityVerified ? 'success' : 'danger'" effect="dark">
            {{ detail.integrityVerified ? '完整性校验通过' : '完整性校验异常' }}
          </el-tag>
        </div>

        <section class="content-section" aria-labelledby="record-content-title">
          <h3 id="record-content-title">病历内容</h3>
          <p class="record-content">{{ detail.content || '该病历暂无正文内容。' }}</p>
        </section>

        <dl class="trust-metadata">
          <div>
            <dt>SM3 摘要</dt>
            <dd>{{ detail.sm3Hash || '—' }}</dd>
          </div>
          <div>
            <dt>链上交易哈希</dt>
            <dd>{{ detail.chainTxHash || '—' }}</dd>
          </div>
        </dl>

        <p class="privacy-note">仅当前登录患者本人可查看；本次查看操作已写入审计日志。</p>
      </article>

      <template #footer>
        <el-button @click="dialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import api from '../../api'

const records = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const detailLoading = ref(false)
const detailError = ref('')
const detail = ref(null)
const selectedRecord = ref(null)
const openingRecordId = ref(null)

const recordTypeLabel = (value) => ({
  OUTPATIENT: '门诊',
  EMERGENCY: '急诊',
  INPATIENT: '住院'
}[value] || value || '未分类')

const formatTime = (value) => {
  if (!value) return '时间未记录'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : new Intl.DateTimeFormat('zh-CN', {
    year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit'
  }).format(date)
}

async function loadRecords() {
  loading.value = true
  try {
    const response = await api.getPatientRecords()
    records.value = response.data || []
  } finally {
    loading.value = false
  }
}

async function loadDetail(record) {
  selectedRecord.value = record
  openingRecordId.value = record.id
  detailLoading.value = true
  detailError.value = ''
  detail.value = null
  try {
    const response = await api.getOwnRecordContent(record.id)
    if (response.code !== 200 || !response.data) {
      throw new Error(response.message || '服务器没有返回病历内容')
    }
    detail.value = response.data
  } catch (error) {
    detailError.value = error?.response?.data?.message || error?.message || '请检查服务状态后重试。'
  } finally {
    detailLoading.value = false
    openingRecordId.value = null
  }
}

async function openRecord(record) {
  dialogVisible.value = true
  await loadDetail(record)
}

async function retryDetail() {
  if (selectedRecord.value) await loadDetail(selectedRecord.value)
}

function resetDetail() {
  detail.value = null
  detailError.value = ''
  selectedRecord.value = null
}

onMounted(loadRecords)
</script>

<style scoped>
.patient-records-page { min-width: 0; }
.page-header { display: flex; align-items: flex-start; justify-content: space-between; gap: 24px; margin-bottom: 20px; }
.page-header h2 { margin: 0; color: var(--med-ink, #102832); font-size: 26px; letter-spacing: -.025em; }
.page-header p { max-width: 68ch; margin: 8px 0 0; color: var(--med-muted, #647b80); line-height: 1.65; }
.record-count { flex: none; margin-top: 4px; }
.records-surface { overflow: hidden; border: 1px solid var(--med-line, rgba(16, 40, 50, .12)); border-radius: 14px; background: #fff; box-shadow: 0 16px 36px -30px rgba(6, 28, 39, .65); }
.records-table { width: 100%; }
.detail-error { display: grid; gap: 16px; justify-items: start; }
.record-detail { color: var(--med-ink, #102832); }
.detail-status { display: flex; align-items: center; justify-content: space-between; gap: 20px; padding-bottom: 18px; border-bottom: 1px solid var(--med-line, rgba(16, 40, 50, .12)); }
.detail-status strong, .detail-status span { display: block; }
.detail-status strong { font-size: 20px; }
.detail-status span { margin-top: 5px; color: var(--med-muted, #647b80); font-size: 13px; }
:deep(.integrity-badge.el-tag--success.el-tag--dark) {
  --el-tag-bg-color: #176b55;
  --el-tag-border-color: #176b55;
  --el-tag-text-color: #fff;
  background-color: #176b55;
  border-color: #176b55;
  color: #fff !important;
  font-weight: 650;
}
:deep(.integrity-badge.el-tag--danger.el-tag--dark) {
  --el-tag-text-color: #fff;
  color: #fff !important;
  font-weight: 650;
}
.content-section { margin-top: 22px; }
.content-section h3 { margin: 0 0 10px; font-size: 15px; }
.record-content { min-height: 112px; margin: 0; padding: 18px; border-radius: 12px; background: #f1f7f5; color: #203d44; font-size: 16px; line-height: 1.85; white-space: pre-wrap; overflow-wrap: anywhere; }
.trust-metadata { display: grid; gap: 12px; margin: 18px 0 0; }
.trust-metadata div { min-width: 0; }
.trust-metadata dt { color: var(--med-muted, #647b80); font-size: 12px; }
.trust-metadata dd { margin: 5px 0 0; color: #37545c; font-family: var(--med-font-data, ui-monospace, monospace); font-size: 12px; overflow-wrap: anywhere; }
.privacy-note { margin: 18px 0 0; color: var(--med-muted, #647b80); font-size: 12px; }
@media (max-width: 640px) {
  .page-header { display: block; }
  .record-count { margin-top: 12px; }
  .detail-status { align-items: flex-start; flex-direction: column; }
  .record-content { padding: 15px; }
}
</style>
