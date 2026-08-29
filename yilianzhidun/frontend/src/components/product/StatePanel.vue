<template><section :class="['state-panel','med-surface',`is-${state}`]" :aria-live="state==='loading'?'polite':undefined"><template v-if="state==='loading'"><div class="med-skeleton icon"></div><div class="med-skeleton line wide"></div><div class="med-skeleton line"></div></template><template v-else><div class="state-icon"><el-icon><component :is="resolvedIcon" /></el-icon></div><h3>{{ title }}</h3><p>{{ description }}</p><div v-if="$slots.action" class="state-action"><slot name="action" /></div></template></section></template>
<script setup>
import { computed } from 'vue'
const props=defineProps({state:{type:String,default:'empty'},title:{type:String,default:'暂无数据'},description:{type:String,default:'当前没有可显示的内容'},icon:{type:String,default:''}})
const resolvedIcon=computed(()=>props.icon||({empty:'FolderOpened',error:'Warning',success:'CircleCheck',disabled:'Lock'}[props.state]||'InfoFilled'))
</script>
<style scoped>
.state-panel {
  display: flex;
  min-height: 220px;
  padding: 32px;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  text-align: center;
}

.state-icon {
  display: grid;
  width: 54px;
  height: 54px;
  place-items: center;
  border-radius: 16px;
  color: var(--med-accent);
  background: var(--med-accent-soft);
  font-size: 24px;
}

h3 {
  margin: 16px 0 0;
  font-size: 16px;
  color: var(--med-ink);
  font-weight: 700;
}

p {
  max-width: 42ch;
  margin: 7px 0 0;
  color: var(--med-ink-muted);
  font-size: 13px;
}

.state-action {
  margin-top: 18px;
}

.is-error .state-icon {
  color: var(--med-danger);
  background: var(--med-danger-soft);
}

.is-success .state-icon {
  color: var(--med-success);
  background: var(--med-success-soft);
}

.med-skeleton.icon {
  width: 52px;
  height: 52px;
}

.med-skeleton.line {
  width: 180px;
  height: 12px;
  margin-top: 12px;
}

.med-skeleton.line.wide {
  width: 240px;
  margin-top: 24px;
}
</style>
