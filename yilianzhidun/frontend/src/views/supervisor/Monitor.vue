<template>
  <div class="monitor">
    <div class="monitor-head">
      <div>
        <h3>转诊监控大屏</h3>
        <p v-if="loadError" class="monitor-error">{{ loadError }}</p>
      </div>
      <el-button :loading="loading" @click="loadAll">刷新数据</el-button>
    </div>

    <el-row :gutter="16" class="stat-row">
      <el-col :span="6"><div class="stat-card"><div class="s-num">{{ stats.total || 0 }}</div><div class="s-label">转诊总量</div></div></el-col>
      <el-col :span="6"><div class="stat-card danger"><div class="s-num">{{ stats.emergency || 0 }}</div><div class="s-label">急诊转诊</div></div></el-col>
      <el-col :span="6"><div class="stat-card"><div class="s-num">{{ stats.normal || 0 }}</div><div class="s-label">普通转诊</div></div></el-col>
      <el-col :span="6"><div class="stat-card success"><div class="s-num">{{ hospitalCount }}</div><div class="s-label">接诊医院</div></div></el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :span="16"><el-card shadow="never"><template #header>近6个月转诊量</template><div ref="monthlyRef" class="chart"></div></el-card></el-col>
      <el-col :span="8"><el-card shadow="never"><template #header>急诊/普通占比</template><div ref="pieRef" class="chart"></div></el-card></el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top:16px">
      <el-col :span="12"><el-card shadow="never"><template #header>各医院接诊负载</template><div ref="loadRef" class="chart"></div></el-card></el-col>
      <el-col :span="12"><el-card shadow="never"><template #header>转诊状态分布</template><div ref="statusRef" class="chart"></div></el-card></el-col>
    </el-row>

    <h3 style="margin-top:20px">核心算法性能指标</h3>
    <el-row :gutter="16">
      <el-col :span="8"><el-card shadow="never"><template #header>国密套件实测耗时</template><div ref="cryptoRef" class="chart"></div></el-card></el-col>
      <el-col :span="8"><el-card shadow="never"><template #header>R-NSGA-III 收敛曲线</template><div ref="convRef" class="chart"></div></el-card></el-col>
      <el-col :span="8">
        <el-card shadow="never">
          <template #header>算法/签名指标</template>
          <div v-if="benchmark" class="algo-metrics">
            <div class="am-row"><span>改进 R-NSGA-III</span><b>{{ benchmark.nsga.iterations }} 次 / {{ benchmark.nsga.solveTimeMs }}ms</b></div>
            <div class="am-row"><span>传统 NSGA-III 基准</span><b>{{ benchmark.nsga.baseline.iterations }} 次 / {{ benchmark.nsga.baseline.timeMs }}ms</b></div>
            <el-divider style="margin:8px 0" />
            <div class="am-row"><span>TLRS 环大小</span><b>{{ benchmark.tlrs.ringSize }} 人</b></div>
            <div class="am-row"><span>TLRS 签名耗时</span><b>{{ benchmark.tlrs.signMs }} ms</b></div>
            <div class="am-row"><span>TLRS 验签耗时</span><b>{{ benchmark.tlrs.verifyMs }} ms</b></div>
            <div class="am-row"><span>单签名大小</span><b>{{ benchmark.tlrs.sizeBytes }} B</b></div>
          </div>
          <el-empty v-else description="加载中" :image-size="60" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onBeforeUnmount, nextTick } from 'vue'
import * as echarts from 'echarts'
import api from '../../api'

const stats = reactive({ total: 0, emergency: 0, normal: 0 })
const hospitalCount = ref(0)
const benchmark = ref(null)
const loading = ref(false)
const loadError = ref('')

const monthlyRef = ref(null)
const pieRef = ref(null)
const loadRef = ref(null)
const statusRef = ref(null)
const cryptoRef = ref(null)
const convRef = ref(null)

const charts = []

const statusText = (s) => ({
  PENDING: '待审批',
  ACCEPTED: '已接收',
  ADMITTED: '已入院',
  REJECTED: '已拒绝',
  COMPLETED: '已完成',
  TIMED_OUT: '已超时',
  IN_EXECUTION: '执行中',
  UNKNOWN: '未知'
}[s] || s)

const unwrap = (res) => {
  if (!res) return {}
  if (res.data && typeof res.data === 'object' && ('total' in res.data || 'monthly' in res.data || 'nsga' in res.data || 'crypto' in res.data)) {
    return res.data
  }
  if ('total' in res || 'monthly' in res || 'nsga' in res) return res
  return res.data || {}
}

const initChart = (el, option) => {
  if (!el) return null
  const existing = echarts.getInstanceByDom(el)
  if (existing) existing.dispose()
  const chart = echarts.init(el)
  chart.setOption(option)
  charts.push(chart)
  return chart
}

const resizeCharts = () => {
  charts.forEach((c) => {
    try { c.resize() } catch {}
  })
}

const renderMonitorCharts = (d) => {
  const monthly = d.monthly || {}
  initChart(monthlyRef.value, {
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 20, bottom: 30 },
    xAxis: { type: 'category', data: Object.keys(monthly) },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{ type: 'line', smooth: true, data: Object.values(monthly), areaStyle: { opacity: 0.2 }, itemStyle: { color: '#0d7c70' } }]
  })

  initChart(pieRef.value, {
    tooltip: { trigger: 'item' },
    series: [{
      type: 'pie', radius: ['40%', '70%'],
      data: [
        { name: '急诊', value: Number(d.emergency) || 0, itemStyle: { color: '#c43d3d' } },
        { name: '普通', value: Number(d.normal) || 0, itemStyle: { color: '#0e7490' } }
      ]
    }]
  })

  const load = d.hospitalLoad || []
  initChart(loadRef.value, {
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 20, bottom: 60 },
    xAxis: { type: 'category', data: load.map(h => h.name), axisLabel: { interval: 0, rotate: 20, fontSize: 10 } },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      { name: '接诊转诊数', type: 'bar', data: load.map(h => h.referralLoad), itemStyle: { color: '#0d7c70' } },
      { name: '候诊人数', type: 'bar', data: load.map(h => h.waitingCount), itemStyle: { color: '#43c6b0' } }
    ],
    legend: { bottom: 0 }
  })

  const status = d.statusDistribution || {}
  initChart(statusRef.value, {
    tooltip: { trigger: 'item' },
    series: [{
      type: 'pie', radius: '65%',
      data: Object.keys(status).map(k => ({ name: statusText(k), value: status[k] }))
    }]
  })
}

const renderBenchmarkCharts = (b) => {
  const crypto = b.crypto || []
  initChart(cryptoRef.value, {
    tooltip: { trigger: 'axis' },
    grid: { left: 50, right: 20, top: 20, bottom: 50 },
    xAxis: { type: 'category', data: crypto.map(c => c.name), axisLabel: { interval: 0, rotate: 25, fontSize: 10 } },
    yAxis: { type: 'value', name: 'ms' },
    series: [{ type: 'bar', data: crypto.map(c => c.actual), itemStyle: { color: '#ad6f0d' } }]
  })

  const conv = (b.nsga && b.nsga.convergence) || []
  initChart(convRef.value, {
    tooltip: { trigger: 'axis' },
    grid: { left: 45, right: 20, top: 20, bottom: 30 },
    xAxis: { type: 'category', data: conv.map((_, i) => i + 1), name: '迭代' },
    yAxis: { type: 'value', name: '前沿均值' },
    series: [{ type: 'line', smooth: true, data: conv, itemStyle: { color: '#0e7490' }, areaStyle: { opacity: 0.15 } }]
  })
}

const loadAll = async () => {
  loading.value = true
  loadError.value = ''
  charts.splice(0).forEach((c) => { try { c.dispose() } catch {} })

  try {
    const res = await api.getMonitorStats()
    const d = unwrap(res)
    stats.total = Number(d.total) || 0
    stats.emergency = Number(d.emergency) || 0
    stats.normal = Number(d.normal) || 0
    hospitalCount.value = (d.hospitalLoad || []).length

    await nextTick()
    renderMonitorCharts(d)
    await nextTick()
    resizeCharts()
    setTimeout(resizeCharts, 80)
    setTimeout(resizeCharts, 320)
  } catch (err) {
    loadError.value = '监控数据加载失败，请点击刷新重试'
    console.error(err)
  }

  try {
    const bres = await api.getBenchmark()
    const b = unwrap(bres)
    benchmark.value = b
    await nextTick()
    renderBenchmarkCharts(b)
    resizeCharts()
  } catch (err) {
    console.error(err)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadAll()
  window.addEventListener('resize', resizeCharts)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeCharts)
  charts.splice(0).forEach((c) => { try { c.dispose() } catch {} })
})
</script>

<style scoped>
.monitor-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 8px;
}
.monitor-head h3 {
  margin: 0;
  color: var(--med-ink);
  font-size: 20px;
  font-weight: 750;
  letter-spacing: -0.02em;
}
.monitor-error {
  margin: 6px 0 0;
  color: var(--med-danger);
  font-size: 13px;
}
.chart {
  width: 100%;
  height: 280px;
  min-height: 280px;
}
.stat-row { margin-bottom: 16px; }
.stat-card {
  background: var(--med-surface);
  border: 1px solid var(--med-border);
  border-radius: var(--med-radius-card);
  padding: 20px;
  text-align: center;
  box-shadow: var(--med-shadow-card);
}
.stat-card.danger .s-num { color: var(--med-danger); }
.stat-card.success .s-num { color: var(--med-success); }
.s-num { font-size: 30px; font-weight: 700; color: var(--med-accent); }
.s-label { font-size: 13px; color: var(--med-ink-muted); margin-top: 6px; }
.algo-metrics { font-size: 13px; }
.am-row { display: flex; justify-content: space-between; padding: 7px 0; color: var(--med-ink-secondary); }
.am-row b { color: var(--med-ink); }
</style>
