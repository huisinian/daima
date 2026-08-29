<template>
  <div>
    <h3>TLRS 环签名管理</h3>
    <p style="color:#909399">查看本院医生公钥环集合，以及个人所有病历/转诊环签名记录。</p>

    <el-row :gutter="16" style="margin-top:12px">
      <el-col :span="10">
        <el-card>
          <template #header>
            <span>本院医生公钥环</span>
            <el-tag size="small" type="info" style="margin-left:8px">环大小 {{ ring.ringSize }}</el-tag>
          </template>
          <el-table :data="ring.members" empty-text="暂无环成员">
            <el-table-column prop="name" label="医生" width="110" />
            <el-table-column prop="fingerprint" label="公钥指纹" show-overflow-tooltip />
          </el-table>
        </el-card>
      </el-col>

      <el-col :span="14">
        <el-card>
          <template #header><span>我的环签名记录</span></template>
          <el-table :data="signatures" v-loading="loading" empty-text="暂无签名记录">
            <el-table-column prop="operationType" label="操作类型" width="150" />
            <el-table-column prop="linkableTag" label="可链接标签 (linkable tag)" show-overflow-tooltip />
            <el-table-column prop="chainTxHash" label="链上交易地址" show-overflow-tooltip />
            <el-table-column prop="createTime" label="时间" width="170" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import api from '../../api'

const ring = ref({ ringSize: 0, members: [] })
const signatures = ref([])
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try {
    const [r, s] = await Promise.all([api.getRingSet(), api.getMySignatures()])
    ring.value = r.data || { ringSize: 0, members: [] }
    signatures.value = s.data || []
  } finally {
    loading.value = false
  }
})
</script>
