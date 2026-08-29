<template>
  <div>
    <h2>转诊流程工作台</h2>
    <el-table :data="orders" v-loading="loading">
      <el-table-column prop="orderNo" label="转诊单号" width="220" />
      <el-table-column prop="patientId" label="患者ID" width="100" />
      <el-table-column prop="status" label="当前状态" width="190" />
      <el-table-column prop="reason" label="转诊原因" />
      <el-table-column label="操作" width="280">
        <template #default="{ row }">
          <el-button v-for="action in actions(row)" :key="action.value" size="small" @click="run(row, action.value)">{{ action.label }}</el-button>
          <el-button v-if="role === 'DOCTOR' && row.status === 'ACCEPTED'" type="success" size="small" @click="openReception(row)">转入确认</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="reasonVisible" title="填写处理原因" width="460px">
      <el-input v-model="reason" type="textarea" :rows="4" />
      <template #footer><el-button @click="reasonVisible=false">取消</el-button><el-button type="primary" @click="submitReason">确认</el-button></template>
    </el-dialog>
    <el-dialog v-model="receptionVisible" title="转入确认" width="520px">
      <el-form :model="reception" label-width="100px">
        <el-form-item label="接诊类型"><el-radio-group v-model="reception.receptionType"><el-radio label="OUTPATIENT">门诊</el-radio><el-radio label="INPATIENT">住院</el-radio></el-radio-group></el-form-item>
        <el-form-item v-if="reception.receptionType==='OUTPATIENT'" label="科室"><el-input v-model="reception.department" /></el-form-item>
        <el-form-item v-if="reception.receptionType==='OUTPATIENT'" label="时间段"><el-input v-model="reception.timeSlot" /></el-form-item>
        <el-form-item v-if="reception.receptionType==='INPATIENT'" label="床位"><el-input v-model="reception.bedNo" /></el-form-item>
        <el-form-item v-if="reception.receptionType==='INPATIENT'" label="初始医嘱"><el-input v-model="reception.initialOrder" type="textarea" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="receptionVisible=false">取消</el-button><el-button type="primary" @click="confirmReception">确认接诊</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../../api'
const role = JSON.parse(localStorage.getItem('user') || '{}').role
const orders=ref([]), loading=ref(false), reasonVisible=ref(false), receptionVisible=ref(false), reason=ref('')
const selected=ref(null), pendingAction=ref('')
const reception=reactive({receptionType:'OUTPATIENT',department:'',timeSlot:'',bedNo:'',initialOrder:''})
const actionMap={
  HOSPITAL_ADMIN:{SUBMITTED:[['HOSPITAL_APPROVE','医院通过'],['RETURN','退回'],['REQUEST_SUPPLEMENT','补充材料']]},
  DEPARTMENT_ADMIN:{HOSPITAL_APPROVED:[['DEPARTMENT_APPROVE','科室通过'],['RETURN','退回'],['REQUEST_SUPPLEMENT','补充材料']]},
  DOCTOR:{DEPARTMENT_APPROVED:[['ACCEPT','接收']],REASSIGNED:[['ACCEPT','接收']],IN_EXECUTION:[['COMPLETE','完成']]}
}
function actions(row){return (actionMap[role]?.[row.status]||[]).map(([value,label])=>({value,label}))}
async function load(){loading.value=true;try{orders.value=(await api.getPendingReferrals()).data||[]}finally{loading.value=false}}
async function run(row,action){selected.value=row;pendingAction.value=action;if(['RETURN','REQUEST_SUPPLEMENT'].includes(action)){reasonVisible.value=true;return}await submit(action,'')}
async function submit(action,why){await api.transitionReferral(selected.value.id,{action,reason:why});ElMessage.success('状态已更新');reasonVisible.value=false;reason.value='';await load()}
async function submitReason(){await submit(pendingAction.value,reason.value)}
function openReception(row){selected.value=row;receptionVisible.value=true}
async function confirmReception(){await api.confirmReferralReception(selected.value.id,reception);ElMessage.success('转入确认完成');receptionVisible.value=false;await load()}
onMounted(load)
</script>
