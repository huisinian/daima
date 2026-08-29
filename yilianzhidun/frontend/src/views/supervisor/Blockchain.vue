<template>
  <div>
    <h3>区块链管理</h3>
    <p style="color:#909399">FISCO BCOS 国密联盟链(4节点 PBFT)三大智能合约存证查询、SM3 哈希比对与批量 TLRS 验签。</p>

    <el-row :gutter="16" style="margin:12px 0">
      <el-col :span="8" v-for="c in contracts" :key="c.name">
        <el-card class="contract-card">
          <div class="contract-name">{{ c.name }}</div>
          <div class="contract-desc">{{ c.description }}</div>
          <div class="contract-tx">{{ c.txCount }} <span>笔交易</span></div>
          <div class="contract-addr">{{ c.address }}</div>
          <el-tag type="success" size="small">{{ c.status }}</el-tag>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :span="12">
        <el-card>
          <template #header><span>SM3 哈希一键比对</span></template>
          <p style="color:#909399;font-size:13px">重算病历明文 SM3 摘要与链上存证哈希比对，检测数据是否被篡改。</p>
          <el-input-number v-model="recordId" :min="1" style="margin-right:12px" />
          <el-button type="primary" :loading="comparing" @click="compare">比对校验</el-button>
          <div v-if="compareResult" style="margin-top:12px">
            <el-descriptions :column="1" border size="small">
              <el-descriptions-item label="链上/存证哈希">
                <span style="font-family:monospace;font-size:12px;word-break:break-all">{{ compareResult.storedHash }}</span>
              </el-descriptions-item>
              <el-descriptions-item label="本地重算哈希">
                <span style="font-family:monospace;font-size:12px;word-break:break-all">{{ compareResult.recomputedHash }}</span>
              </el-descriptions-item>
              <el-descriptions-item label="结论">
                <el-tag :type="compareResult.match ? 'success' : 'danger'">{{ compareResult.message }}</el-tag>
              </el-descriptions-item>
            </el-descriptions>
          </div>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card>
          <template #header>
            <div style="display:flex;justify-content:space-between;align-items:center">
              <span>批量 TLRS 验签</span>
              <el-button type="primary" size="small" :loading="verifying" @click="batchVerify">开始批量验签</el-button>
            </div>
          </template>
          <div v-if="verifyResult" class="verify-summary">
            <div class="vs-item"><div class="vs-num">{{ verifyResult.total }}</div><div class="vs-label">总签名</div></div>
            <div class="vs-item ok"><div class="vs-num">{{ verifyResult.valid }}</div><div class="vs-label">验签通过</div></div>
            <div class="vs-item bad"><div class="vs-num">{{ verifyResult.invalid }}</div><div class="vs-label">验签失败</div></div>
          </div>
          <el-table v-if="verifyResult" :data="verifyResult.details" height="240" style="margin-top:12px">
            <el-table-column prop="logId" label="日志ID" width="80" />
            <el-table-column prop="operationType" label="操作" width="150" />
            <el-table-column label="结果">
              <template #default="{ row }">
                <el-tag :type="row.valid ? 'success' : 'danger'" size="small">{{ row.valid ? '有效' : '无效' }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import api from '../../api'
import { ElMessage } from 'element-plus'

const contracts = ref([])
const recordId = ref(1)
const comparing = ref(false)
const compareResult = ref(null)
const verifying = ref(false)
const verifyResult = ref(null)

const compare = async () => {
  comparing.value = true
  try {
    const res = await api.compareHash({ recordId: recordId.value })
    compareResult.value = res.data
  } finally {
    comparing.value = false
  }
}

const batchVerify = async () => {
  verifying.value = true
  try {
    const res = await api.batchVerify()
    verifyResult.value = res.data
    ElMessage.success('批量验签完成')
  } finally {
    verifying.value = false
  }
}

onMounted(async () => {
  const res = await api.getContracts()
  contracts.value = res.data || []
})
</script>

<style scoped>
.contract-card { text-align:center; }
.contract-name { font-size:16px; font-weight:700; color:var(--med-ink); }
.contract-desc { font-size:12px; color:var(--med-ink-muted); margin:6px 0; }
.contract-tx { font-size:26px; font-weight:700; color:var(--med-accent); }
.contract-tx span { font-size:12px; color:var(--med-ink-muted); }
.contract-addr { font-family:var(--med-font-data); font-size:11px; color:var(--med-ink-muted); word-break:break-all; margin:6px 0; }
.verify-summary { display:flex; gap:12px; }
.vs-item { flex:1; text-align:center; background:var(--med-surface-muted); border:1px solid var(--med-border); border-radius:10px; padding:12px; }
.vs-item.ok { background:var(--med-success-soft); border-color:rgba(36,118,109,.25); }
.vs-item.bad { background:var(--med-danger-soft); border-color:rgba(178,56,56,.24); }
.vs-num { font-size:22px; font-weight:700; color:var(--med-accent); }
.vs-item.ok .vs-num { color:var(--med-success); }
.vs-item.bad .vs-num { color:var(--med-danger); }
.vs-label { font-size:12px; color:var(--med-ink-muted); }
</style>
