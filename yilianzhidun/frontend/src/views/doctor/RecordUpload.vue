<template>
  <div>
    <h3>上传病历</h3>
    <el-card style="max-width:700px;margin-top:16px">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="120px">
        <el-form-item label="患者ID" prop="patientId">
          <el-input-number v-model="form.patientId" :min="1" />
        </el-form-item>
        <el-form-item label="病历类型" prop="recordType">
          <el-select v-model="form.recordType" placeholder="请选择">
            <el-option label="门诊病历" value="OUTPATIENT" />
            <el-option label="住院病历" value="INPATIENT" />
            <el-option label="急诊病历" value="EMERGENCY" />
          </el-select>
        </el-form-item>
        <el-form-item label="主诉" prop="chiefComplaint">
          <div style="width:100%">
            <el-input v-model="form.chiefComplaint" type="textarea" :rows="2" placeholder="患者主要症状及持续时间" />
            <el-button size="small" type="primary" plain style="margin-top:8px" :loading="drafting" @click="genDraft">
              AI 根据主诉生成病历草稿
            </el-button>
          </div>
        </el-form-item>
        <el-form-item label="现病史" prop="presentIllness">
          <el-input v-model="form.presentIllness" type="textarea" :rows="3" placeholder="发病过程、诊疗经过等" />
        </el-form-item>
        <el-form-item label="既往史" prop="pastHistory">
          <el-input v-model="form.pastHistory" type="textarea" :rows="2" placeholder="既往疾病史、手术史、过敏史等" />
        </el-form-item>
        <el-form-item label="检查结果">
          <el-input v-model="form.examResult" type="textarea" :rows="2" placeholder="辅助检查结果" />
        </el-form-item>
        <el-form-item label="用药方案">
          <el-input v-model="form.medication" type="textarea" :rows="2" placeholder="用药方案" />
        </el-form-item>
        <el-form-item label="护理饮食建议">
          <el-input v-model="form.nursingAdvice" type="textarea" :rows="2" placeholder="护理与饮食建议" />
        </el-form-item>
        <el-form-item label="AI 病历摘要">
          <div style="width:100%">
            <el-button size="small" plain :loading="summarizing" @click="genSummary">AI 一键生成规范摘要</el-button>
            <el-input v-if="form.summary" v-model="form.summary" type="textarea" :rows="3" style="margin-top:8px" />
          </div>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSubmit" :loading="submitting">提交病历(SM4加密 + TLRS环签名 + 上链)</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import api from '../../api'
import { ElMessage } from 'element-plus'

const submitting = ref(false)
const drafting = ref(false)
const summarizing = ref(false)
const formRef = ref(null)

const form = reactive({
  patientId: 1,
  recordType: 'OUTPATIENT',
  chiefComplaint: '',
  presentIllness: '',
  pastHistory: '',
  examResult: '',
  medication: '',
  nursingAdvice: '',
  summary: ''
})

const buildContent = () => JSON.stringify({
  chiefComplaint: form.chiefComplaint,
  presentIllness: form.presentIllness,
  pastHistory: form.pastHistory,
  examResult: form.examResult,
  medication: form.medication,
  nursingAdvice: form.nursingAdvice,
  summary: form.summary
})

const genDraft = async () => {
  if (!form.chiefComplaint.trim()) {
    ElMessage.warning('请先填写主诉')
    return
  }
  drafting.value = true
  try {
    const res = await api.generateDraft(form.chiefComplaint.trim())
    form.presentIllness = res.data.draft
    ElMessage.success('AI 病历草稿已生成，请医生核对修改')
  } finally {
    drafting.value = false
  }
}

const genSummary = async () => {
  summarizing.value = true
  try {
    const res = await api.generateSummary(buildContent())
    form.summary = res.data.summary
    ElMessage.success('AI 摘要已生成')
  } finally {
    summarizing.value = false
  }
}

const rules = {
  patientId: [{ required: true, message: '请输入患者ID' }],
  recordType: [{ required: true, message: '请选择病历类型' }],
  chiefComplaint: [{ required: true, message: '请输入主诉' }],
  presentIllness: [{ required: true, message: '请输入现病史' }],
  pastHistory: [{ required: true, message: '请输入既往史' }]
}

const handleSubmit = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await api.uploadRecord({
      patientId: form.patientId,
      recordType: form.recordType,
      content: buildContent()
    })
    ElMessage.success('病历上传成功，已SM4加密、生成TLRS环签名并上链存证')
    form.chiefComplaint = ''
    form.presentIllness = ''
    form.pastHistory = ''
    form.examResult = ''
    form.medication = ''
    form.nursingAdvice = ''
    form.summary = ''
  } catch { /* error handled by interceptor */ } finally {
    submitting.value = false
  }
}
</script>
