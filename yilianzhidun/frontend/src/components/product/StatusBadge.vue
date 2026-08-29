<template><span :class="['status-badge', `is-${presentation.tone}`]"><el-icon><component :is="presentation.icon" /></el-icon>{{ presentation.label }}</span></template>
<script setup>
import { computed } from 'vue'
import { getStatusPresentation, getRiskPresentation, getAdapterPresentation } from '../../utils/presentation'
const props=defineProps({ value:{type:String,default:''}, kind:{type:String,default:'status'} })
const presentation=computed(()=>({risk:getRiskPresentation,adapter:getAdapterPresentation,status:getStatusPresentation}[props.kind](props.value)))
</script>
<style scoped>
.status-badge {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  min-height: 28px;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 650;
  white-space: nowrap;
  border: 1px solid transparent;
}

.status-badge .el-icon {
  font-size: 14px;
}

.is-success {
  color: var(--med-success);
  background: var(--med-success-soft);
  border-color: rgba(31, 122, 92, 0.14);
}

.is-warning {
  color: var(--med-warning);
  background: var(--med-warning-soft);
  border-color: rgba(173, 111, 13, 0.16);
}

.is-danger {
  color: var(--med-danger);
  background: var(--med-danger-soft);
  border-color: rgba(196, 61, 61, 0.14);
}

.is-info {
  color: var(--med-info);
  background: var(--med-info-soft);
  border-color: rgba(51, 100, 155, 0.14);
}

.is-neutral {
  color: var(--med-ink-secondary);
  background: var(--med-surface-strong);
  border-color: var(--med-border);
}
</style>
