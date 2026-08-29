<template><article :class="['metric-tile','med-surface',`is-${tone}`]"><div class="metric-top"><span class="metric-icon"><el-icon><component :is="icon" /></el-icon></span><slot name="trend" /></div><span class="metric-label">{{ label }}</span><strong class="med-data">{{ displayValue }}<small v-if="unit">{{ unit }}</small></strong><p v-if="hint">{{ hint }}</p></article></template>
<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useReducedMotion } from '../../composables/useReducedMotion'
const props=defineProps({label:{type:String,required:true},value:{type:[Number,String],default:0},unit:{type:String,default:''},hint:{type:String,default:''},icon:{type:String,default:'DataLine'},tone:{type:String,default:'accent'}})
const shown=ref(props.value);const reduced=useReducedMotion();let frame
const animate=()=>{cancelAnimationFrame(frame);const target=Number(props.value);if(reduced.value||!Number.isFinite(target)){shown.value=props.value;return}const start=performance.now();const run=now=>{const p=Math.min((now-start)/480,1);shown.value=Math.round(target*(1-Math.pow(1-p,3)));if(p<1)frame=requestAnimationFrame(run)};frame=requestAnimationFrame(run)}
onMounted(animate);watch(()=>props.value,animate);const displayValue=computed(()=>shown.value)
</script>
<style scoped>
.metric-tile {
  display: flex;
  min-height: 150px;
  padding: 20px;
  flex-direction: column;
  position: relative;
  overflow: hidden;
  transition: border-color var(--med-motion-base) var(--med-ease-out), box-shadow var(--med-motion-base) var(--med-ease-out), transform var(--med-motion-base) var(--med-ease-out);
}

.metric-tile::after {
  content: "";
  position: absolute;
  width: 120px;
  height: 120px;
  right: -46px;
  top: -52px;
  border-radius: 50%;
  background: radial-gradient(circle, var(--med-accent-softer), transparent 70%);
  pointer-events: none;
}

.metric-tile:hover {
  border-color: var(--med-border-strong);
  box-shadow: var(--med-shadow-raised);
  transform: translateY(-2px);
}

.metric-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.metric-icon {
  display: grid;
  width: 38px;
  height: 38px;
  place-items: center;
  border-radius: 11px;
  color: var(--med-accent);
  background: var(--med-accent-soft);
}

.metric-label {
  margin-top: 18px;
  color: var(--med-ink-muted);
  font-size: 12px;
  font-weight: 600;
}

.metric-tile strong {
  margin-top: 4px;
  color: var(--med-ink);
  font-family: var(--med-font-display);
  font-size: 30px;
  font-weight: 750;
  line-height: 1.12;
  letter-spacing: -0.02em;
}

.metric-tile small {
  margin-left: 5px;
  color: var(--med-ink-muted);
  font: 600 12px var(--med-font-sans);
}

.metric-tile p {
  margin: 8px 0 0;
  color: var(--med-ink-muted);
  font-size: 12px;
}

.is-warning .metric-icon {
  color: var(--med-warning);
  background: var(--med-warning-soft);
}

.is-danger .metric-icon {
  color: var(--med-danger);
  background: var(--med-danger-soft);
}

.is-ai .metric-icon {
  color: var(--med-ai);
  background: var(--med-ai-soft);
}
</style>
