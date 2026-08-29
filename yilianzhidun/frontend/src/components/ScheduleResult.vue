<template>
  <div v-if="schedule" class="schedule-result">
    <div class="metrics">
      <div class="metric">
        <div class="m-value">{{ schedule.iterations }}</div>
        <div class="m-label">迭代次数</div>
      </div>
      <div class="metric">
        <div class="m-value">{{ schedule.solveTimeMs }}<span class="unit">ms</span></div>
        <div class="m-label">求解耗时</div>
      </div>
      <div class="metric baseline">
        <div class="m-value">{{ baselineIter }}<span class="unit">/{{ baselineTime }}ms</span></div>
        <div class="m-label">传统 NSGA-III 基准</div>
      </div>
      <div class="metric">
        <div class="m-value">{{ (schedule.recommended || []).length }}</div>
        <div class="m-label">帕累托最优医院</div>
      </div>
    </div>

    <el-row :gutter="16" style="margin-top:12px">
      <el-col :span="12">
        <div ref="radarRef" style="width:100%;height:300px"></div>
      </el-col>
      <el-col :span="12">
        <div class="rank-list">
          <div v-for="(h, i) in schedule.recommended" :key="i" class="rank-item">
            <div class="rank-badge" :class="'rank-' + (i + 1)">{{ i + 1 }}</div>
            <div class="rank-main">
              <div class="rank-name">{{ h.name }} <span class="rank-score">综合 {{ h.score }}</span></div>
              <div class="ind-bars">
                <div class="ind" v-for="(label, k) in indLabels" :key="k">
                  <span class="ind-label">{{ label }}</span>
                  <el-progress :percentage="indVal(h, k)" :stroke-width="8" :show-text="false"
                    :color="indColors[k]" style="flex:1" />
                  <span class="ind-num">{{ indVal(h, k) }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted } from 'vue'
import * as echarts from 'echarts'

const props = defineProps({ schedule: { type: Object, default: null } })

const radarRef = ref(null)
let chart = null

const indLabels = ['专科匹配度', '候诊评分', '历史治愈率', '交通评分']
const indKeys = ['specialtyMatch', 'waitingScore', 'cureRate', 'trafficScore']
const indColors = ['#1890ff', '#52c41a', '#faad14', '#722ed1']

const baselineIter = computed(() => props.schedule?.baseline?.iterations ?? 420)
const baselineTime = computed(() => props.schedule?.baseline?.timeMs ?? 12600)

const indVal = (h, k) => {
  const v = h.indicators ? h.indicators[indKeys[k]] : 0
  return Math.round(v || 0)
}

const renderRadar = () => {
  if (!radarRef.value || !props.schedule) return
  if (!chart) chart = echarts.init(radarRef.value)
  const recommended = props.schedule.recommended || []
  const indicator = indLabels.map(name => ({ name, max: 100 }))
  const series = recommended.map((h, i) => ({
    name: h.name,
    value: indKeys.map(key => h.indicators ? Math.round(h.indicators[key] || 0) : 0),
    areaStyle: { opacity: 0.1 }
  }))
  chart.setOption({
    tooltip: {},
    legend: { bottom: 0, type: 'scroll', textStyle: { fontSize: 11 } },
    radar: {
      indicator,
      radius: '62%',
      axisName: { fontSize: 11, color: '#475569' }
    },
    series: [{ type: 'radar', data: series }]
  })
  chart.resize()
}

watch(() => props.schedule, () => nextTick(renderRadar), { deep: true })
onMounted(() => nextTick(renderRadar))
</script>

<style scoped>
.metrics { display:flex; gap:12px; }
.metric { flex:1; background:#f8fafc; border-radius:10px; padding:14px; text-align:center; }
.metric.baseline { background:#fff7e6; }
.m-value { font-size:22px; font-weight:700; color:#1890ff; }
.metric.baseline .m-value { color:#d48806; }
.unit { font-size:12px; color:#94a3b8; margin-left:2px; }
.m-label { font-size:12px; color:#64748b; margin-top:4px; }
.rank-list { display:flex; flex-direction:column; gap:10px; }
.rank-item { display:flex; gap:12px; padding:12px; background:#f8fafc; border-radius:10px; }
.rank-badge { width:30px; height:30px; border-radius:50%; color:#fff; font-weight:700; display:flex; align-items:center; justify-content:center; flex-shrink:0; }
.rank-1 { background:linear-gradient(135deg,#ffd700,#ffb800); }
.rank-2 { background:linear-gradient(135deg,#c0c0c0,#a0a0a0); }
.rank-3 { background:linear-gradient(135deg,#cd7f32,#b87333); }
.rank-main { flex:1; }
.rank-name { font-weight:600; color:#1f2937; margin-bottom:6px; }
.rank-score { font-size:12px; color:#1890ff; font-weight:500; margin-left:6px; }
.ind-bars { display:flex; flex-direction:column; gap:4px; }
.ind { display:flex; align-items:center; gap:8px; }
.ind-label { font-size:11px; color:#64748b; width:64px; }
.ind-num { font-size:11px; color:#1f2937; width:28px; text-align:right; }
</style>
